package com.hnau.campus.ai;

import java.util.List;
import java.util.function.Consumer;

/**
 * 模型客户端：屏蔽具体协议差异，编排器只依赖本接口
 */
public interface ModelClient {

    /**
     * 非流式调用，一次返回完整回答
     *
     * @throws AiModelException 密钥无效、超时、限流、返回异常等
     */
    ChatResult complete(List<ChatMessage> messages);

    /**
     * 流式调用，逐片回调增量文本
     *
     * @param onDelta 增量文本回调
     * @return 完整回答与 token 统计
     * @throws AiModelException 同上
     */
    ChatResult stream(List<ChatMessage> messages, Consumer<String> onDelta);

    /** 探活：GET {base-url}/models 是否可达（结果缓存 60 秒） */
    boolean reachable();
}