package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 宿舍楼栋
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_dorm_building")
public class DormBuilding extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 楼栋名称 */
    private String buildingName;

    /** 适用性别：M男/F女/MIX混住 */
    private String gender;

    /** 区域/园区 */
    private String area;

    /** 楼层数（展示用） */
    private Integer floors;

    /** 备注 */
    private String remark;

    /** 状态：1启用 0停用 */
    private Integer status;
}
