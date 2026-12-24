package com.hnau.campus.dto;

/**
 * AI 对话参数
 *
 * @param question       问题内容
 * @param conversationId 会话 ID，为空时由服务端新建
 * @param stream         是否流式返回，为空时取服务端默认配置
 */
public record AiChatDTO(String question, String conversationId, Boolean stream) {
}