package com.hnau.campus.ai;

import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.service.AiService;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * AI 编排器：守卫 → 意图路由 → 预取数据 → 提示词 → 模型调用 → 失败降级规则引擎
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiOrchestrator {

    private static final long CACHE_TTL_MS = 10 * 60 * 1000L;

    private static final int CACHE_MAX_SIZE = 200;

    private final AiProperties properties;

    private final AiGuard guard;

    private final ModelClient modelClient;

    private final IntentRouter intentRouter;

    private final ToolRegistry toolRegistry;

    private final AiPromptBuilder promptBuilder;

    private final AiConversationStore conversationStore;

    private final AiService ruleAiService;

    private final MeterRegistry meterRegistry;

    /** 同用户同一问题的短时缓存：key = userId|question */
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    /** 流式输出线程池，避免占用 Tomcat 工作线程 */
    private final ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "ai-chat");
        thread.setDaemon(true);
        return thread;
    });

    private record CacheEntry(String answer, List<String> tools, long expireAt) {
    }

    /** 运行状态：前端徽标与运维探活使用 */
    public Map<String, Object> status() {
        Map<String, Object> data = new LinkedHashMap<>();
        boolean ready = properties.isEnabled() && properties.configured();
        data.put("enabled", properties.isEnabled());
        data.put("configured", properties.configured());
        data.put("provider", properties.getProvider());
        data.put("model", properties.getModel());
        data.put("mode", ready ? "model" : "rule");
        data.put("reachable", ready && modelClient.reachable());
        data.put("stream", properties.isStream());
        data.put("fallback", properties.isFallbackToRule());
        data.put("historyRounds", properties.getHistoryRounds());
        data.put("limits", Map.of(
                "perUserPerMinute", properties.getRateLimit().getPerUserPerMinute(),
                "globalPerMinute", properties.getRateLimit().getGlobalPerMinute()));
        return data;
    }

    /**
     * 同步问答（保留 /ai/ask 既有契约，只追加 mode/model/degraded 等字段）
     */
    public Map<String, Object> ask(LoginUser user, String question, String conversationId) {
        long start = System.currentTimeMillis();
        String q = guard.normalize(question);
        String convId = resolveConversationId(user, conversationId);
        String role = user == null ? "" : user.role();

        String answer = null;
        String mode = "rule";
        String degradeReason = null;
        String intent = "common";
        List<String> tools = new ArrayList<>();
        int promptTokens = 0;
        int completionTokens = 0;

        if (q.isEmpty()) {
            answer = "请输入你想咨询的问题，例如「近 7 天各班级出勤率如何？」";
        } else {
            degradeReason = decide(user, q);
            String context = conversationStore.lastUserQuestion(user == null ? null : user.id(), convId);
            CacheEntry cached = degradeReason == null && context == null ? getCache(user, q) : null;
            if (degradeReason == null && cached != null) {
                answer = cached.answer();
                tools = cached.tools();
                mode = "model";
            } else if (degradeReason == null) {
                try {
                    IntentRouter.Route route = intentRouter.route(q, role, context);
                    intent = route.intent();
                    List<ToolRegistry.ToolSnapshot> snapshots = collect(user, route, tools);
                    List<ChatMessage> history = conversationStore.history(
                            user == null ? null : user.id(), convId, properties.getHistoryRounds());
                    List<ChatMessage> messages = promptBuilder.build(user, q, snapshots, history);
                    ChatResult result = modelClient.complete(messages);
                    answer = decorate(result);
                    mode = "model";
                    promptTokens = result.promptTokens();
                    completionTokens = result.completionTokens();
                    if (context == null) {
                        putCache(user, q, answer, tools);
                    }
                } catch (AiModelException e) {
                    degradeReason = e.reason();
                }
            }
        }

        if (answer == null) {
            Map<String, Object> rule = ruleAiService.ask(q);
            answer = String.valueOf(rule.getOrDefault("answer", "暂无回答"));
            mode = "rule";
        }

        if (!q.isEmpty() && user != null) {
            conversationStore.append(user.id(), convId, ChatMessage.user(q));
            conversationStore.append(user.id(), convId, ChatMessage.assistant(answer));
        }

        long latency = System.currentTimeMillis() - start;
        boolean degraded = "rule".equals(mode);
        recordMetrics(mode, intent, latency);
        if (degraded) {
            log.info("AI 降级到规则引擎：reason={} userId={} question={}", degradeReason,
                    user == null ? null : user.id(), abbreviate(q));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("answer", answer);
        data.put("suggestions", ruleAiService.suggestions());
        data.put("conversationId", convId);
        data.put("mode", mode);
        data.put("model", "model".equals(mode) ? properties.getModel() : "rule-engine");
        data.put("degraded", degraded);
        data.put("degradedReason", degraded ? (degradeReason == null ? "fallback" : degradeReason) : null);
        data.put("intent", intent);
        data.put("tools", tools);
        data.put("latencyMs", latency);
        data.put("tokens", Map.of("prompt", promptTokens, "completion", completionTokens));
        return data;
    }

    /**
     * 流式问答：SSE 事件 meta → delta* → done，异常时追加 error
     */
    public SseEmitter stream(LoginUser user, String question, String conversationId) {
        SseEmitter emitter = new SseEmitter((long) properties.getStreamTimeoutMs());
        executor.execute(() -> {
            UserContext.set(user);
            long start = System.currentTimeMillis();
            String q = guard.normalize(question);
            String convId = resolveConversationId(user, conversationId);
            String role = user == null ? "" : user.role();
            StringBuilder received = new StringBuilder();
            try {
                emitter.onTimeout(emitter::complete);
                emitter.onError(error -> log.warn("AI 流式连接异常：{}", error.getMessage()));

                String reason = q.isEmpty() ? "empty-question" : decide(user, q);
                if (reason != null) {
                    Map<String, Object> meta = new LinkedHashMap<>();
                    meta.put("conversationId", convId);
                    meta.put("mode", "rule");
                    meta.put("model", "rule-engine");
                    meta.put("degraded", true);
                    meta.put("degradedReason", reason);
                    meta.put("tools", List.of());
                    send(emitter, "meta", meta);
                    String answer = q.isEmpty()
                            ? "请输入你想咨询的问题，例如「近 7 天各班级出勤率如何？」"
                            : String.valueOf(ruleAiService.ask(q).getOrDefault("answer", "暂无回答"));
                    streamText(emitter, answer);
                    appendConversation(user, convId, q, answer);
                    sendDone(emitter, "rule", reason, List.of(), start, 0, 0, convId);
                    return;
                }

                IntentRouter.Route route = intentRouter.route(q, role,
                        conversationStore.lastUserQuestion(user == null ? null : user.id(), convId));
                List<String> tools = new ArrayList<>();
                List<ToolRegistry.ToolSnapshot> snapshots = collect(user, route, tools);
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("conversationId", convId);
                meta.put("mode", "model");
                meta.put("model", properties.getModel());
                meta.put("degraded", false);
                meta.put("intent", route.intent());
                meta.put("tools", tools);
                send(emitter, "meta", meta);

                List<ChatMessage> history = conversationStore.history(
                        user == null ? null : user.id(), convId, properties.getHistoryRounds());
                List<ChatMessage> messages = promptBuilder.build(user, q, snapshots, history);

                ChatResult result;
                try {
                    result = modelClient.stream(messages, delta -> {
                        received.append(delta);
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("text", delta);
                        send(emitter, "delta", data);
                    });
                } catch (AiModelException e) {
                    log.warn("AI 流式调用失败：reason={} message={}", e.reason(), e.getMessage());
                    Map<String, Object> error = new LinkedHashMap<>();
                    error.put("code", e.reason());
                    error.put("message", e.getMessage());
                    send(emitter, "error", error);
                    if (received.length() == 0 && properties.isFallbackToRule()) {
                        String answer = String.valueOf(ruleAiService.ask(q).getOrDefault("answer", "暂无回答"));
                        streamText(emitter, answer);
                        appendConversation(user, convId, q, answer);
                        sendDone(emitter, "rule", e.reason(), tools, start, 0, 0, convId);
                    } else {
                        appendConversation(user, convId, q, received.toString());
                        sendDone(emitter, "model", e.reason(), tools, start, 0, 0, convId);
                    }
                    return;
                }

                String answer = decorate(result);
                if (result.truncated()) {
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("text", "（回答已达长度上限，可继续追问）");
                    send(emitter, "delta", data);
                }
                appendConversation(user, convId, q, answer);
                putCache(user, q, answer, tools);
                sendDone(emitter, "model", null, tools, start,
                        result.promptTokens(), result.completionTokens(), convId);
            } catch (Exception e) {
                log.error("AI 流式处理异常", e);
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("code", "internal");
                error.put("message", "AI 助手暂时不可用，请稍后重试");
                send(emitter, "error", error);
            } finally {
                UserContext.clear();
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                    // 连接已被客户端关闭
                }
            }
        });
        return emitter;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
        try {
            executor.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ============================== 内部方法 ==============================

    /** 是否可以调用模型：null 放行，否则返回降级原因 */
    private String decide(LoginUser user, String question) {
        if (!properties.isEnabled()) {
            return "disabled";
        }
        if (!properties.configured()) {
            return "no-key";
        }
        return guard.check(user == null ? null : user.id(), question);
    }

    /** 顺序执行路由命中的工具，失败的工具自动跳过 */
    private List<ToolRegistry.ToolSnapshot> collect(LoginUser user, IntentRouter.Route route, List<String> labels) {
        List<ToolRegistry.ToolSnapshot> snapshots = new ArrayList<>();
        String role = user == null ? "" : user.role();
        for (String name : route.tools()) {
            ToolRegistry.ToolSnapshot snapshot = toolRegistry.invoke(name, role, route.args());
            if (snapshot != null) {
                snapshots.add(snapshot);
                labels.add(snapshot.label());
            }
        }
        return snapshots;
    }

    /** 把规则答案按句子切片发送，模拟增量输出 */
    private void streamText(SseEmitter emitter, String answer) {
        if (answer == null || answer.isEmpty()) {
            return;
        }
        int chunk = 24;
        for (int i = 0; i < answer.length(); i += chunk) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("text", answer.substring(i, Math.min(answer.length(), i + chunk)));
            if (!send(emitter, "delta", data)) {
                return;
            }
            try {
                Thread.sleep(30L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void sendDone(SseEmitter emitter, String mode, String reason, List<String> tools,
                          long start, int promptTokens, int completionTokens, String convId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("conversationId", convId);
        data.put("mode", mode);
        data.put("model", "model".equals(mode) ? properties.getModel() : "rule-engine");
        data.put("degraded", "rule".equals(mode));
        data.put("degradedReason", reason);
        data.put("tools", tools);
        data.put("latencyMs", System.currentTimeMillis() - start);
        data.put("tokens", Map.of("prompt", promptTokens, "completion", completionTokens));
        send(emitter, "done", data);
        recordMetrics(mode, "chat", System.currentTimeMillis() - start);
    }

    private boolean send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void appendConversation(LoginUser user, String convId, String question, String answer) {
        if (user == null || question == null || question.isEmpty()) {
            return;
        }
        conversationStore.append(user.id(), convId, ChatMessage.user(question));
        conversationStore.append(user.id(), convId, ChatMessage.assistant(answer));
    }

    private String resolveConversationId(LoginUser user, String conversationId) {
        if (conversationId != null && !conversationId.isBlank()) {
            return conversationId;
        }
        return conversationStore.create(user == null ? null : user.id());
    }

    /** 截断提示 */
    private String decorate(ChatResult result) {
        return result.truncated() ? result.content() + "\n\n（回答已达长度上限，可继续追问）" : result.content();
    }

    private CacheEntry getCache(LoginUser user, String question) {
        CacheEntry entry = cache.get(cacheKey(user, question));
        if (entry == null) {
            return null;
        }
        if (entry.expireAt() < System.currentTimeMillis()) {
            cache.remove(cacheKey(user, question));
            return null;
        }
        return entry;
    }

    private void putCache(LoginUser user, String question, String answer, List<String> tools) {
        if (cache.size() > CACHE_MAX_SIZE) {
            long now = System.currentTimeMillis();
            cache.entrySet().removeIf(item -> item.getValue().expireAt() < now);
            if (cache.size() > CACHE_MAX_SIZE) {
                cache.clear();
            }
        }
        cache.put(cacheKey(user, question), new CacheEntry(answer, List.copyOf(tools),
                System.currentTimeMillis() + CACHE_TTL_MS));
    }

    private String cacheKey(LoginUser user, String question) {
        return (user == null ? 0L : user.id()) + "|" + question;
    }

    private void recordMetrics(String mode, String intent, long latency) {
        try {
            meterRegistry.counter("campus.ai.request", "mode", mode, "intent", intent).increment();
            meterRegistry.timer("campus.ai.latency", "mode", mode).record(Duration.ofMillis(latency));
        } catch (Exception e) {
            log.debug("AI 指标记录失败：{}", e.getMessage());
        }
    }

    private String abbreviate(String text) {
        return text.length() > 60 ? text.substring(0, 60) + "..." : text;
    }
}