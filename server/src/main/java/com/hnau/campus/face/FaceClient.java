package com.hnau.campus.face;

/**
 * 人脸服务客户端：Java 只依赖这个接口，换实现不影响业务层
 */
public interface FaceClient {

    /** 探活（内部缓存 5 秒） */
    FaceModels.Health health();

    /** 单图特征 */
    FaceModels.EmbedResult embed(String image);

    /** 多帧注册（双模板） */
    FaceModels.EnrollResult enroll(java.util.List<String> images);

    /** 1:1 比对 + 可选活体；threshold 支持单人阈值覆盖 */
    FaceModels.VerifyResult verify(double[] referenceFeature, String probeImage, java.util.List<String> frames,
                                   boolean liveness, double threshold);

    /** 最近一次失败原因，用于状态页展示 */
    String lastError();
}