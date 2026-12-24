package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 课程
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_course")
public class Course extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课程编号 */
    private String courseCode;

    /** 课程名称 */
    private String courseName;

    /** 授课教师ID */
    private Long teacherId;

    /** 上课班级ID */
    private Long classId;

    /** 学分 */
    private BigDecimal credit;

    /** 学期，如 2026-2027-1 */
    private String semester;

    /** 星期 1-7 */
    private Integer weekday;

    /** 开始节次 */
    private Integer startSection;

    /** 结束节次 */
    private Integer endSection;

    /** 上课教室 */
    private String classroom;
}