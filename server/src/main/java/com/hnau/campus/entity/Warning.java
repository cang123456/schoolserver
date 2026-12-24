package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学业预警
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_warning")
public class Warning extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID */
    private Long studentId;

    /** 预警类型：考勤/成绩/学分 */
    private String warningType;

    /** HIGH/MEDIUM/LOW */
    private String level;

    /** 预警内容 */
    private String content;

    /** PENDING/HANDLED */
    private String status;

    /** 处理意见 */
    private String handleRemark;

    /** 处理时间 */
    private LocalDateTime handleTime;
}