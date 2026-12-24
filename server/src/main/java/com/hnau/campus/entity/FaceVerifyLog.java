package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 人脸核验日志：每次比对留痕，便于调阈值和复盘误拒
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_face_verify_log")
public class FaceVerifyLog extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 场景：ENROLL 注册 / VERIFY 主动核验 / CHECK 打卡 */
    private String scene;

    /** 相似度分数 */
    private Double score;

    /** 当次阈值 */
    private Double threshold;

    /** 是否通过：1 通过 0 未通过 */
    private Integer passed;

    /** 活体结果：passed / failed / skipped */
    private String liveness;

    /** 失败短码 */
    private String reason;

    /** 服务耗时（毫秒） */
    private Integer latencyMs;
}