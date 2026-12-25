package com.hnau.campus.service;

import com.hnau.campus.common.BizException;
import com.hnau.campus.config.DormProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 选房单机限流（参考 AiGuard 固定窗口）
 * <p>按学生维度限制：同一秒最多 N 次、同一分钟最多 M 次，超限返回 42900。</p>
 */
@Component
@RequiredArgsConstructor
public class DormRateLimiter {

    private final DormProperties properties;

    private final Map<Long, Window> windows = new ConcurrentHashMap<>();

    /**
     * 校验并记录一次选房请求，超限抛 42900
     */
    public void checkSelect(Long userId) {
        long now = System.currentTimeMillis();
        long currentSecond = now / 1000L;
        long currentMinute = now / 60_000L;
        Window window = windows.computeIfAbsent(userId, k -> new Window());
        boolean limited;
        synchronized (window) {
            if (window.minute != currentMinute) {
                window.minute = currentMinute;
                window.minuteCount = 0;
            }
            if (currentSecond - window.lastSecond < Math.max(1, properties.getSelectRatePerSecond())) {
                limited = true;
            } else if (window.minuteCount >= properties.getSelectRatePerMinute()) {
                limited = true;
            } else {
                window.lastSecond = currentSecond;
                window.minuteCount++;
                limited = false;
            }
        }
        if (limited) {
            throw new BizException(42900, "操作过于频繁，请稍后再试");
        }
    }

    private static final class Window {
        private long minute = -1L;
        private int minuteCount = 0;
        private long lastSecond = -1L;
    }
}
