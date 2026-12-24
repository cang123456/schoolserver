package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单/按钮
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父级ID，0 为根 */
    private Long parentId;

    /** 菜单名称 */
    private String menuName;

    /** M 目录 / C 菜单 / F 按钮 */
    private String menuType;

    /** 路由路径 */
    private String path;

    /** 前端组件相对路径 */
    private String component;

    /** 权限标识，如 system:user:add */
    private String perms;

    /** 图标 */
    private String icon;

    /** 显示顺序 */
    private Integer sort;

    /** 1显示 0隐藏 */
    private Integer visible;

    /** 1正常 0停用 */
    private Integer status;

    private LocalDateTime createTime;
}