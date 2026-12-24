package com.hnau.campus.controller;

import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.entity.SysRole;
import com.hnau.campus.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 角色管理与菜单授权
 */
@RestController
@RequestMapping("/system/roles")
@RequiredArgsConstructor
public class SysRoleController {

    private final RoleService roleService;

    /** 角色列表 */
    @GetMapping
    @RequiresPerm("system:role:list")
    public R<List<SysRole>> list() {
        return R.ok(roleService.listRoles());
    }

    /** 新增角色 */
    @PostMapping
    @RequiresPerm("system:role:add")
    @OperLog(title = "角色管理", type = BusinessType.INSERT)
    public R<Void> create(@RequestBody SysRole role) {
        roleService.create(role);
        return R.ok();
    }

    /** 修改角色 */
    @PutMapping("/{id}")
    @RequiresPerm("system:role:edit")
    @OperLog(title = "角色管理", type = BusinessType.UPDATE)
    public R<Void> update(@PathVariable Long id, @RequestBody SysRole role) {
        roleService.update(id, role);
        return R.ok();
    }

    /** 删除角色 */
    @DeleteMapping("/{id}")
    @RequiresPerm("system:role:remove")
    @OperLog(title = "角色管理", type = BusinessType.DELETE)
    public R<Void> remove(@PathVariable Long id) {
        roleService.remove(id);
        return R.ok();
    }

    /** 角色已授权的菜单ID */
    @GetMapping("/{id}/menus")
    @RequiresPerm("system:role:permi")
    public R<List<Long>> menus(@PathVariable Long id) {
        return R.ok(roleService.menuIds(id));
    }

    /** 重新分配角色菜单权限 */
    @PutMapping("/{id}/menus")
    @RequiresPerm("system:role:permi")
    @OperLog(title = "角色授权", type = BusinessType.UPDATE)
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        roleService.assignMenus(id, body == null ? null : body.get("menuIds"));
        return R.ok();
    }
}