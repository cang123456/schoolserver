package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 宿舍房间
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_dorm_room")
public class DormRoom extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 楼栋ID */
    private Long buildingId;

    /** 楼层 */
    private Integer floorNo;

    /** 房间号 */
    private String roomNo;

    /** 房型：STANDARD标准间/OTHER */
    private String roomType;

    /** 状态：1启用 0停用 */
    private Integer status;
}
