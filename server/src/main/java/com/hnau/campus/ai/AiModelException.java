package com.hnau.campus.ai;

/**
 * 模型调用异常，携带中文提示与可审计的失败原因
 * <p>reason 取值：no-key / disabled / invalid-key / model-not-found / rate-limit /
 * server-error / timeout / network / parse-error / empty / http-error</p>
 */
public class AiModelException extends RuntimeException {

    private final String reason;

    public AiModelException(String reason, String message) {
        super(message);
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }
}