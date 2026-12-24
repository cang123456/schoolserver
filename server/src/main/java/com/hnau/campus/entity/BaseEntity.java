package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体基类：统一审计字段与逻辑删除标记
 * <p>create_by / create_time / update_by / update_time 由 {@code MyMetaObjectHandler} 自动填充，
 * del_flag 由 MyBatis-Plus 逻辑删除机制维护，业务代码不再手写。</p>
 */
@Data
public class BaseEntity implements Serializable {

    /** 创建人ID */
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 修改人ID */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /** 修改时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除：1 已删除 0 正常 */
    @TableLogic
    @TableField(select = false)
    private Integer delFlag;
}