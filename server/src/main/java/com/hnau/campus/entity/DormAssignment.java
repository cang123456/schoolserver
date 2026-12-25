package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 床位分配记录
 * <p>表上的生成列 active_student_id / active_bed_id 仅用于唯一约束，不映射到实体。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_dorm_assignment")
public class DormAssignment extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 选房批次ID */
    private Long sessionId;

    /** 学生用户ID */
    private Long studentId;

    /** 楼栋ID */
    private Long buildingId;

    /** 房间ID */
    private Long roomId;

    /** 床位ID */
    private Long bedId;

    /** 状态：0有效 1已释放 2已作废 */
    private Integer status;

    /** 选房时间 */
    private LocalDateTime assignedTime;

    /** 释放时间 */
    private LocalDateTime releaseTime;

    /** 释放原因 */
    private String releaseReason;

    /** 释放操作人 */
    private Long releaseBy;
}
