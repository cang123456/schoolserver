package com.hnau.campus.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OpenAI 兼容协议客户端：POST {base-url}/chat/completions
 * <p>零新增依赖，使用 Boot 自带的 RestClient + Jackson 手写解析，适配 DeepSeek / 通义兼容模式 / 内网网关 / 本地 Ollama。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAiCompatibleModelClient implements ModelClient {

    private final AiProperties properties;

    private final ObjectMapper objectMapper;

    private volatile RestClient restClient;

    private volatile long probeTime = 0L;

    private volatile boolean probeResult = false;

    @Override
    public ChatResult complete(List<ChatMessage> messages) {
        Map<String, Object> body = payload(messages, false);
        try {
            return client().post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        String text = readAll(response.getBody());
                        if (status < 200 || status >= 300) {
                            throw translate(status);
                        }
                        return parseComplete(text);
                    });
        } catch (AiModelException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new AiModelException("timeout", "模型响应超时，请稍后重试");
        } catch (Exception e) {
            log.warn("模型非流式调用失败：{}", e.getMessage());
            throw new AiModelException("network", "模型服务连接失败");
        }
    }

    @Override
    public ChatResult stream(List<ChatMessage> messages, Consumer<String> onDelta) {
        Map<String, Object> body = payload(messages, true);
        try {
            return client().post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .body(body)
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        if (status < 200 || status >= 300) {
                            readAll(response.getBody());
                            throw translate(status);
                        }
                        return parseStream(response.getBody(), onDelta);
                    });
        } catch (AiModelException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new AiModelException("timeout", "模型响应超时，请稍后重试");
        } catch (Exception e) {
            log.warn("模型流式调用失败：{}", e.getMessage());
            throw new AiModelException("network", "模型服务连接失败");
        }
    }

    @Override
    public boolean reachable() {
        long now = System.currentTimeMillis();
        if (now - probeTime < 60_000L) {
            return probeResult;
        }
        synchronized (this) {
            if (now - probeTime < 60_000L) {
                return probeResult;
            }
            boolean ok;
            try {
                ok = client().get()
                        .uri("/models")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                        .exchange((request, response) -> response.getStatusCode().is2xxSuccessful());
            } catch (Exception e) {
                ok = false;
            }
            probeResult = ok;
            probeTime = System.currentTimeMillis();
            return ok;
        }
    }

    /** 惰性构建 RestClient，超时配置来自 campus.ai */
    private RestClient client() {
        RestClient local = restClient;
        if (local != null) {
            return local;
        }
        synchronized (this) {
            if (restClient == null) {
                SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
                factory.setConnectTimeout(properties.getConnectTimeoutMs());
                factory.setReadTimeout(properties.getReadTimeoutMs());
                restClient = RestClient.builder()
                        .baseUrl(properties.getBaseUrl())
                        .requestFactory(factory)
                        .build();
            }
            return restClient;
        }
    }

    /** 组装 OpenAI 兼容请求体 */
    private Map<String, Object> payload(List<ChatMessage> messages, boolean stream) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("messages", messages.stream()
                .map(item -> Map.of("role", item.role(), "content", item.content()))
                .toList());
        body.put("temperature", properties.getTemperature());
        body.put("max_tokens", properties.getMaxTokens());
        body.put("stream", stream);
        // 推理模型默认先输出思考过程，演示场景关闭以保证首字速度
        body.put("enable_thinking", properties.isEnableThinking());
        return body;
    }

    /** 解析非流式响应：content 为空时回落 reasoning_content */
    private ChatResult parseComplete(String text) throws IOException {
        JsonNode root = objectMapper.readTree(text);
        JsonNode choice = root.path("choices").path(0);
        String content = choice.path("message").path("content").asText("");
        if (content.isBlank()) {
            content = choice.path("message").path("reasoning_content").asText("");
        }
        if (content.isBlank()) {
            throw new AiModelException("empty", "模型返回内容为空");
        }
        int promptTokens = root.path("usage").path("prompt_tokens").asInt(0);
        int completionTokens = root.path("usage").path("completion_tokens").asInt(0);
        String finishReason = choice.path("finish_reason").asText("");
        return new ChatResult(content.trim(), promptTokens, completionTokens, finishReason);
    }

    /** 解析 SSE 流：逐行读取 data: {...}，遇 [DONE] 结束 */
    private ChatResult parseStream(java.io.InputStream body, Consumer<String> onDelta) throws IOException {
        StringBuilder full = new StringBuilder();
        int promptTokens = 0;
        int completionTokens = 0;
        String finishReason = "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if (data.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(data)) {
                    break;
                }
                JsonNode node = objectMapper.readTree(data);
                JsonNode usage = node.path("usage");
                if (!usage.isMissingNode()) {
                    promptTokens = usage.path("prompt_tokens").asInt(promptTokens);
                    completionTokens = usage.path("completion_tokens").asInt(completionTokens);
                }
                JsonNode choice = node.path("choices").path(0);
                String delta = choice.path("delta").path("content").asText("");
                if (!delta.isEmpty()) {
                    full.append(delta);
                    onDelta.accept(delta);
                }
                String finish = choice.path("finish_reason").asText("");
                if (!finish.isEmpty()) {
                    finishReason = finish;
                }
            }
        }
        if (full.length() == 0) {
            throw new AiModelException("empty", "模型返回内容为空");
        }
        return new ChatResult(full.toString(), promptTokens, completionTokens, finishReason);
    }

    private String readAll(java.io.InputStream body) throws IOException {
        return new String(body.readAllBytes(), StandardCharsets.UTF_8);
    }

    /** HTTP 状态码翻译为中文异常 */
    private AiModelException translate(int status) {
        if (status == 401 || status == 403) {
            return new AiModelException("invalid-key", "AI 密钥无效，请联系管理员");
        }
        if (status == 404) {
            return new AiModelException("model-not-found", "模型或接口地址不存在");
        }
        if (status == 429) {
            return new AiModelException("rate-limit", "模型服务繁忙，请稍后重试");
        }
        if (status >= 500) {
            return new AiModelException("server-error", "模型服务暂时不可用");
        }
        return new AiModelException("http-error", "模型调用失败（HTTP " + status + "）");
    }
}