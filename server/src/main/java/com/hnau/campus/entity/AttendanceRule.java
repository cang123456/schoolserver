package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalTime;

/**
 * 考勤规则
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_attendance_rule")
public class AttendanceRule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称 */
    private String ruleName;

    /** 上班（上课）时间 */
    private LocalTime workStart;

    /** 下班（下课）时间 */
    private LocalTime workEnd;

    /** 允许迟到分钟数 */
    private Integer lateMinutes;

    /** 允许早退分钟数 */
    private Integer earlyMinutes;

    /** 考勤WiFi名称 */
    private String wifiName;

    /** 考勤地点 */
    private String address;

    /** 定位半径（米） */
    private Integer radius;

    /** 1启用 0停用 */
    private Integer enable;
}