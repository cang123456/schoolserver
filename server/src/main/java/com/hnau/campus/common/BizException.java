package com.hnau.campus.common;

/**
 * 业务异常，由全局异常处理器转换为统一响应体
 */
public class BizException extends RuntimeException {

    private final int code;

    /** 可选附带数据（如时段状态、分配信息），为空时响应 data 为 null */
    private final Object data;

    public BizException(String message) {
        this(400, message, null);
    }

    public BizException(int code, String message) {
        this(code, message, null);
    }

    public BizException(int code, String message, Object data) {
        super(message);
        this.code = code;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public Object getData() {
        return data;
    }
}