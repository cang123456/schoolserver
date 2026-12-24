package com.hnau.campus.ai;

/**
 * 模型调用结果
 *
 * @param content          回答正文（已去除首尾空白）
 * @param promptTokens     输入 token 数，流式且未返回 usage 时为 0
 * @param completionTokens 输出 token 数，流式且未返回 usage 时为 0
 * @param finishReason     结束原因：stop / length / 空
 */
public record ChatResult(String content, int promptTokens, int completionTokens, String finishReason) {

    /** 是否因长度被截断 */
    public boolean truncated() {
        return "length".equals(finishReason);
    }
}