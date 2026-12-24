package com.hnau.campus.face;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 人脸识别配置，对应 application.yml 的 campus.face 段
 * <p>默认全部关闭，行为与「未接入人脸」时完全一致；开启后由 Python 服务承担推理，Java 只负责鉴权与落库。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "campus.face")
public class FaceProperties {

    /** 总开关：false 时打卡流程不触碰人脸逻辑 */
    private boolean enabled = false;

    /** 识别提供方：remote（Python 服务）/ none */
    private String provider = "remote";

    /** Python 服务地址 */
    private String serviceUrl = "http://127.0.0.1:8000";

    /** 共享密钥，与 Python 侧 FACE_TOKEN 一致；只从环境变量注入 */
    private String token = "";

    /** 打卡强制程度：optional 服务不可用也能打卡 / required 必须核验通过 */
    private String mode = "optional";

    /** 全局相似度阈值，同人一般 0.6 以上 */
    private double threshold = 0.5;

    /** 特征维度，与 Python 侧模型一致 */
    private int featureDim = 512;

    /** 活体级别：L0 关闭 / L1 帧间活体 */
    private String liveness = "L1";

    /** 单用户连续失败上限 */
    private int maxRetry = 3;

    /** 失败锁定分钟数 */
    private int lockMinutes = 10;

    /** 连接超时 */
    private int connectTimeoutMs = 1000;

    /** 读取超时 */
    private int readTimeoutMs = 3000;

    /** 连续失败达到该次数后熔断 */
    private int breakerFailures = 5;

    /** 熔断持续秒数 */
    private int breakerSeconds = 30;

    /** 打卡照片保留天数，到期由定时任务清理 */
    private int photoRetentionDays = 30;

    /** 是否启用 L1 帧间活体 */
    public boolean livenessEnabled() {
        return liveness != null && !"L0".equalsIgnoreCase(liveness);
    }

    /** 是否强制通过才能打卡 */
    public boolean required() {
        return "required".equalsIgnoreCase(mode);
    }
}