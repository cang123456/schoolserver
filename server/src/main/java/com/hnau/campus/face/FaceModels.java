package com.hnau.campus.face;

import java.util.List;

/**
 * 人脸服务的数据模型，与 Python 侧 /v1/* 返回结构一一对应
 */
public final class FaceModels {

    private FaceModels() {
    }

    /** /healthz */
    public record Health(String status, String version, String device, String provider, boolean ready) {
    }

    /** /v1/detect */
    public record DetectResult(int count, List<Object> faces, int latencyMs) {
    }

    /** /v1/embed */
    public record EmbedResult(double[] feature, double quality, int dim, int latencyMs) {
    }

    /** /v1/enroll */
    public record EnrollResult(double[] feature, double quality, int templCount, List<Double> pairScores, int latencyMs) {
    }

    /** /v1/verify */
    public record VerifyResult(boolean passed, double score, double threshold, String liveness,
                               String reason, double quality, int latencyMs) {
    }
}