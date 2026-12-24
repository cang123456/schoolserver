package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 人脸底照（一人一条）
 * <p>特征为 512 维 L2 归一化向量，JSON 数组字符串存储；原图只存 URL，不落二进制。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_face_profile")
public class FaceProfile extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID（sys_user.id），唯一 */
    private Long userId;

    /** 底照访问地址 */
    private String imageUrl;

    /** 特征向量（JSON 数组文本） */
    private String feature;

    /** 单人阈值覆盖，为空则用全局阈值 */
    private Double thresholdOverride;

    /** 注册质量分（0-100） */
    private Double quality;

    /** 模板数量：1 或 2 */
    private Integer templCount;

    /** 特征来源，如 w600k_mbf */
    private String provider;

    /** 状态：1 生效 / 0 停用（学生撤回后置 0，记录保留） */
    private Integer status;
}