package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教室
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_classroom")
public class Classroom extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 教学楼 */
    private String building;

    /** 教室号 */
    private String roomNo;

    /** 容量 */
    private Integer capacity;

    /** 教室类型：普通教室/多媒体教室/机房 */
    private String roomType;

    /** 1可用 0停用 */
    private Integer status;

    /** 设备说明 */
    private String devices;
}