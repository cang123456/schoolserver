package com.hnau.campus.service;

import com.hnau.campus.entity.SysMenu;
import com.hnau.campus.mapper.SysMenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 权限与菜单业务：按角色标识缓存菜单与权限标识，角色/菜单变更后调用 {@link #evictAll()} 即时生效
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    /** 超管角色：不做细粒度校验 */
    private static final String SUPER_ROLE = "admin";

    private final SysMenuMapper menuMapper;

    /** roleKey -> 授权菜单（含目录/菜单/按钮） */
    private final Map<String, List<SysMenu>> menuCache = new ConcurrentHashMap<>();

    /** 角色被授权的菜单，来自 sys_role_menu 关联 */
    public List<SysMenu> menus(String roleKey) {
        if (roleKey == null || roleKey.isBlank()) {
            return List.of();
        }
        return menuCache.computeIfAbsent(roleKey, menuMapper::selectByRoleKey);
    }

    /** 角色的权限标识集合 */
    public Set<String> perms(String roleKey) {
        Set<String> result = new LinkedHashSet<>();
        for (SysMenu menu : menus(roleKey)) {
            if (menu.getPerms() != null && !menu.getPerms().isBlank()) {
                result.add(menu.getPerms());
            }
        }
        return result;
    }

    /** 是否具备指定权限标识 */
    public boolean hasPerm(String roleKey, String perm) {
        if (perm == null || perm.isBlank() || SUPER_ROLE.equals(roleKey)) {
            return true;
        }
        return perms(roleKey).contains(perm);
    }

    /** 当前角色的菜单树（M/C/F，children 为下级节点） */
    public List<Map<String, Object>> menuTree(String roleKey) {
        return buildTree(menus(roleKey));
    }

    /** 全量菜单树，供菜单管理页维护 */
    public List<Map<String, Object>> allMenuTree() {
        List<SysMenu> all = menuMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        return buildTree(all);
    }

    /** 清除所有角色的菜单与权限缓存 */
    public void evictAll() {
        menuCache.clear();
    }

    /** 平铺菜单转树 */
    private List<Map<String, Object>> buildTree(List<SysMenu> menus) {
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            nodes.put(menu.getId(), toNode(menu));
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : nodes.values()) {
            Long parentId = (Long) node.get("parentId");
            Map<String, Object> parent = parentId == null ? null : nodes.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(node);
            }
        }
        return roots;
    }

    private Map<String, Object> toNode(SysMenu menu) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", menu.getId());
        node.put("parentId", menu.getParentId());
        node.put("menuName", menu.getMenuName());
        node.put("menuType", menu.getMenuType());
        node.put("path", menu.getPath());
        node.put("component", menu.getComponent());
        node.put("perms", menu.getPerms());
        node.put("icon", menu.getIcon());
        node.put("sort", menu.getSort());
        node.put("visible", menu.getVisible());
        node.put("children", new ArrayList<Map<String, Object>>());
        return node;
    }
}