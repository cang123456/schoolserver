package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.SysMenu;
import com.hnau.campus.mapper.SysMenuMapper;
import com.hnau.campus.mapper.SysRoleMenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 菜单管理业务：菜单树查询与维护，变更后清空权限缓存
 */
@Service
@RequiredArgsConstructor
public class MenuService {

    private final SysMenuMapper menuMapper;

    private final SysRoleMenuMapper roleMenuMapper;

    private final PermissionService permissionService;

    /** 全量菜单树 */
    public List<Map<String, Object>> tree() {
        return permissionService.allMenuTree();
    }

    /** 新增菜单/按钮 */
    public void create(SysMenu menu) {
        validate(menu);
        menu.setId(null);
        menu.setParentId(menu.getParentId() == null ? 0L : menu.getParentId());
        menu.setSort(menu.getSort() == null ? 0 : menu.getSort());
        menu.setVisible(menu.getVisible() == null ? 1 : menu.getVisible());
        menu.setStatus(menu.getStatus() == null ? 1 : menu.getStatus());
        menuMapper.insert(menu);
        permissionService.evictAll();
    }

    /** 修改菜单/按钮 */
    public void update(Long id, SysMenu menu) {
        if (id == null || menuMapper.selectById(id) == null) {
            throw new BizException("菜单不存在");
        }
        if (id.equals(menu.getParentId())) {
            throw new BizException("上级菜单不能是自己");
        }
        validate(menu);
        menu.setId(id);
        menuMapper.updateById(menu);
        permissionService.evictAll();
    }

    /** 删除菜单：存在下级或已被角色引用时禁止删除 */
    public void remove(Long id) {
        if (id == null || menuMapper.selectById(id) == null) {
            throw new BizException("菜单不存在");
        }
        Long children = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("请先删除下级菜单");
        }
        roleMenuMapper.deleteByMenuId(id);
        menuMapper.deleteById(id);
        permissionService.evictAll();
    }

    private void validate(SysMenu menu) {
        if (menu == null || menu.getMenuName() == null || menu.getMenuName().isBlank()) {
            throw new BizException("菜单名称不能为空");
        }
        if (menu.getMenuType() == null || !"MCF".contains(menu.getMenuType())) {
            throw new BizException("菜单类型只能是 M/C/F");
        }
    }
}