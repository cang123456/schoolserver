package com.hnau.campus.face;

/**
 * 人脸服务异常：reason 为固定短码，便于前端与日志区分「服务不可用」和「核验不通过」
 */
public class FaceServiceException extends RuntimeException {

    /** 短码：unreachable / timeout / no-face / multi-face / low-quality / bad-image / liveness / not-ready / bad-response */
    private final String reason;

    public FaceServiceException(String reason, String message) {
        super(message);
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }

    /** 是否属于「服务侧不可用」，这类情况允许 optional 模式降级 */
    public boolean unreachable() {
        return "unreachable".equals(reason) || "timeout".equals(reason)
                || "not-ready".equals(reason) || "bad-response".equals(reason);
    }
}