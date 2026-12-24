package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 考勤记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_attendance")
public class Attendance extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID */
    private Long studentId;

    /** 课程ID（可为空，表示日常打卡） */
    private Long courseId;

    /** 考勤日期 */
    private LocalDate attendDate;

    /** 打卡类型：IN签到 / OUT签退 */
    private String checkType;

    /** NORMAL/LATE/EARLY/ABSENT/LEAVE */
    private String status;

    /** 打卡时间 */
    private LocalDateTime checkTime;

    /** 打卡地点 */
    private String location;

    /** 打卡设备 */
    private String device;

    /** 人脸打卡照片地址，非人脸打卡为空 */
    private String photoUrl;

    /** 人脸相似度分（0-100），未比对为空 */
    private Double faceScore;

    private String remark;
}