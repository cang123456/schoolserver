package com.hnau.campus.face;

/**
 * 打卡时的人脸核验结论
 *
 * @param enabled  人脸功能是否开启
 * @param supplied 是否提交了采集帧
 * @param verified 是否核验通过
 * @param degraded 是否降级（服务不可用或未通过，按 optional 规则仍允许写库）
 * @param score    相似度分数
 * @param reason   失败短码
 * @param message  给前端的提示语
 */
public record FaceCheckOutcome(boolean enabled, boolean supplied, boolean verified,
                               boolean degraded, Double score, String reason, String message) {

    public static FaceCheckOutcome disabled() {
        return new FaceCheckOutcome(false, false, false, false, null, null, null);
    }
}