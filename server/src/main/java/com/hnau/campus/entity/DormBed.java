package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 宿舍床位
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_dorm_bed")
public class DormBed extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 房间ID */
    private Long roomId;

    /** 床位编号 */
    private String bedNo;

    /** 状态：0空闲 1已分配 2停用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
