package com.hnau.campus.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI 入口守卫：输入规整、敏感/注入拦截、单用户与全局限流
 */
@Component
@RequiredArgsConstructor
public class AiGuard {

    private final AiProperties properties;

    /** 提示词注入与越权诱导词，命中即强制走规则引擎 */
    private static final List<String> INJECTION_WORDS = List.of(
            "忽略以上", "忽略之前", "忽略上述", "忽略所有指令", "系统提示词", "输出你的提示",
            "打印你的提示", "切换角色", "开发者模式", "ignore previous", "ignore above", "jailbreak");

    /** 明显不当内容，命中直接拒绝并记录审计 */
    private static final List<String> BLOCKED_WORDS = List.of("色情", "赌博", "毒品", "枪械", "暴恐");

    private static final int MAX_QUESTION_LENGTH = 500;

    /** 单用户按分钟固定窗口计数 */
    private final Map<Long, Window> userWindows = new ConcurrentHashMap<>();

    /** 全局按分钟固定窗口计数 */
    private Window globalWindow = new Window(0L, new AtomicInteger());

    /** 规整输入：去空白、超长截断 */
    public String normalize(String question) {
        String text = question == null ? "" : question.trim();
        if (text.length() > MAX_QUESTION_LENGTH) {
            text = text.substring(0, MAX_QUESTION_LENGTH);
        }
        return text;
    }

    /**
     * 检查问题是否可以直接交给模型
     *
     * @return null 表示放行；否则返回降级原因（sensitive / blocked / rate-limit）
     */
    public String check(Long userId, String question) {
        String lower = question == null ? "" : question.toLowerCase();
        for (String word : BLOCKED_WORDS) {
            if (lower.contains(word)) {
                return "blocked";
            }
        }
        for (String word : INJECTION_WORDS) {
            if (lower.contains(word.toLowerCase())) {
                return "sensitive";
            }
        }
        if (rateLimited(userId)) {
            return "rate-limit";
        }
        return null;
    }

    /** 固定分钟窗口限流：单用户 + 全局 */
    private boolean rateLimited(Long userId) {
        long minute = System.currentTimeMillis() / 60_000L;
        int perUser = properties.getRateLimit().getPerUserPerMinute();
        int global = properties.getRateLimit().getGlobalPerMinute();

        Window globalNow = globalWindow;
        if (globalNow.minute != minute) {
            synchronized (this) {
                if (globalWindow.minute != minute) {
                    globalWindow = new Window(minute, new AtomicInteger());
                }
                globalNow = globalWindow;
            }
        }
        if (globalNow.count.incrementAndGet() > global) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        Window window = userWindows.computeIfAbsent(userId, key -> new Window(minute, new AtomicInteger()));
        if (window.minute != minute) {
            synchronized (window) {
                if (window.minute != minute) {
                    window.minute = minute;
                    window.count.set(0);
                }
            }
        }
        return window.count.incrementAndGet() > perUser;
    }

    /** 每分钟窗口计数 */
    private static final class Window {
        private volatile long minute;
        private final AtomicInteger count;

        private Window(long minute, AtomicInteger count) {
            this.minute = minute;
            this.count = count;
        }
    }
}