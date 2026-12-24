package com.hnau.campus.ai;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 大模型接入配置，对应 application.yml 的 campus.ai 段
 * <p>默认值保证「零配置可跑」：未配置密钥时自动降级到规则引擎。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "campus.ai")
public class AiProperties {

    /** 总开关：false 时直接走规则引擎 */
    private boolean enabled = true;

    /** 供应商标识，仅用于展示 */
    private String provider = "openai-compatible";

    /** OpenAI 兼容协议地址（末尾不带 /chat/completions） */
    private String baseUrl = "https://ws-fnkwccg0p9sy8jaz.cn-beijing.maas.aliyuncs.com/compatible-mode/v1";

    /** 密钥，仅从环境变量 CAMPUS_AI_API_KEY 注入，不入库不入日志 */
    private String apiKey = "";

    private String model = "deepseek-v4.1-flash";

    private double temperature = 0.3;

    /** 单次输出上限，过小会导致推理模型只输出思考过程 */
    private int maxTokens = 1200;

    private int connectTimeoutMs = 5000;

    private int readTimeoutMs = 30000;

    /** 流式整体超时 */
    private int streamTimeoutMs = 90000;

    /** 是否优先流式（仅影响前端默认行为） */
    private boolean stream = true;

    /** 多轮上下文保留轮数 */
    private int historyRounds = 6;

    /** 失败时是否降级规则引擎 */
    private boolean fallbackToRule = true;

    /** 是否开启深度思考：deepseek 推理模型默认先输出 reasoning_content，演示场景关闭 */
    private boolean enableThinking = false;

    /** 允许调用的工具分类白名单 */
    private List<String> allowedTools = List.of("attendance", "grade", "leave", "warning", "classroom");

    private RateLimit rateLimit = new RateLimit();

    /** 是否已配置密钥 */
    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** 限流配置 */
    @Data
    public static class RateLimit {
        private int perUserPerMinute = 20;
        private int globalPerMinute = 300;
    }
}