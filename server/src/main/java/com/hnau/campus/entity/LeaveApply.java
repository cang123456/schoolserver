package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 请假申请
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_leave")
public class LeaveApply extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID */
    private Long studentId;

    /** 请假类型：事假/病假/公假/其他 */
    private String leaveType;

    /** 请假事由 */
    private String reason;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 请假天数 */
    private BigDecimal days;

    /** 附件地址 */
    private String attachment;

    /** PENDING/APPROVED/REJECTED */
    private String status;

    /** 审批人ID */
    private Long approverId;

    /** 审批时间 */
    private LocalDateTime approveTime;

    /** 审批意见 */
    private String approveRemark;
}