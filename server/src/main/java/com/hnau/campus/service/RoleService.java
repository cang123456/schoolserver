package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.SysRole;
import com.hnau.campus.mapper.SysRoleMapper;
import com.hnau.campus.mapper.SysRoleMenuMapper;
import com.hnau.campus.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 角色管理业务：角色增删改查与菜单授权，变更后清空权限缓存
 */
@Service
@RequiredArgsConstructor
public class RoleService {

    /** 内置超管角色标识，禁止删除 */
    private static final String SUPER_ROLE = "admin";

    private final SysRoleMapper roleMapper;

    private final SysRoleMenuMapper roleMenuMapper;

    private final SysUserRoleMapper userRoleMapper;

    private final PermissionService permissionService;

    /** 角色列表 */
    public List<SysRole> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getSort)
                .orderByAsc(SysRole::getId));
    }

    /** 新增角色 */
    public void create(SysRole role) {
        if (role == null || role.getRoleName() == null || role.getRoleName().isBlank()) {
            throw new BizException("角色名称不能为空");
        }
        if (role.getRoleKey() == null || role.getRoleKey().isBlank()) {
            throw new BizException("角色标识不能为空");
        }
        Long exists = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, role.getRoleKey()));
        if (exists != null && exists > 0) {
            throw new BizException("角色标识已存在");
        }
        role.setId(null);
        role.setSort(role.getSort() == null ? 0 : role.getSort());
        role.setStatus(role.getStatus() == null ? 1 : role.getStatus());
        roleMapper.insert(role);
        permissionService.evictAll();
    }

    /** 修改角色 */
    public void update(Long id, SysRole role) {
        if (getRole(id) == null) {
            throw new BizException("角色不存在");
        }
        if (role.getRoleKey() != null && !role.getRoleKey().isBlank()) {
            Long exists = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleKey, role.getRoleKey())
                    .ne(SysRole::getId, id));
            if (exists != null && exists > 0) {
                throw new BizException("角色标识已存在");
            }
        }
        role.setId(id);
        roleMapper.updateById(role);
        permissionService.evictAll();
    }

    /** 删除角色：内置超管与仍有用户的角色不允许删除 */
    public void remove(Long id) {
        SysRole role = getRole(id);
        if (role == null) {
            throw new BizException("角色不存在");
        }
        if (SUPER_ROLE.equals(role.getRoleKey())) {
            throw new BizException("超级管理员角色不允许删除");
        }
        if (userRoleMapper.countByRoleId(id) > 0) {
            throw new BizException("该角色下仍有用户，不能删除");
        }
        roleMenuMapper.deleteByRoleId(id);
        roleMapper.deleteById(id);
        permissionService.evictAll();
    }

    /** 角色已授权的菜单ID */
    public List<Long> menuIds(Long roleId) {
        if (getRole(roleId) == null) {
            throw new BizException("角色不存在");
        }
        return roleMenuMapper.selectMenuIds(roleId);
    }

    /** 重新分配角色菜单权限 */
    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        if (getRole(roleId) == null) {
            throw new BizException("角色不存在");
        }
        roleMenuMapper.deleteByRoleId(roleId);
        if (menuIds != null) {
            for (Long menuId : menuIds) {
                if (menuId != null) {
                    roleMenuMapper.insert(roleId, menuId);
                }
            }
        }
        permissionService.evictAll();
    }

    private SysRole getRole(Long id) {
        return id == null ? null : roleMapper.selectById(id);
    }
}