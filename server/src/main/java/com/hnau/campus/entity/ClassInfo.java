package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 班级
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_class")
public class ClassInfo extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 班级名称 */
    private String className;

    private String college;

    private String major;

    /** 年级（入学年份） */
    private Integer gradeYear;

    /** 班主任ID */
    private Long headTeacherId;

    /** 学生人数 */
    private Integer studentCount;
}