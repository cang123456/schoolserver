package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hnau.campus.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单 Mapper
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 按角色标识查询其被授权的启用菜单（admin 在初始化数据中已授权全部菜单） */
    @Select("SELECT m.* FROM sys_menu m "
            + "JOIN sys_role_menu rm ON rm.menu_id = m.id "
            + "JOIN sys_role r ON r.id = rm.role_id "
            + "WHERE r.role_key = #{roleKey} AND r.del_flag = 0 AND r.status = 1 AND m.status = 1 "
            + "ORDER BY m.sort, m.id")
    List<SysMenu> selectByRoleKey(@Param("roleKey") String roleKey);
}