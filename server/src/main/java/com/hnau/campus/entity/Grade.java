package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 成绩
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_grade")
public class Grade extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID */
    private Long studentId;

    /** 课程ID */
    private Long courseId;

    /** 分数 */
    private BigDecimal score;

    /** 绩点 */
    private BigDecimal gpa;

    /** 考试类型：期中/期末/补考 */
    private String examType;

    /** 学期 */
    private String semester;
}