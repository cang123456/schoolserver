package com.hnau.campus.controller;

import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.entity.SysMenu;
import com.hnau.campus.service.MenuService;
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
 * 菜单管理
 */
@RestController
@RequestMapping("/system/menus")
@RequiredArgsConstructor
public class SysMenuController {

    private final MenuService menuService;

    /** 全量菜单树 */
    @GetMapping
    @RequiresPerm("system:menu:list")
    public R<List<Map<String, Object>>> tree() {
        return R.ok(menuService.tree());
    }

    /** 新增菜单/按钮 */
    @PostMapping
    @RequiresPerm("system:menu:add")
    @OperLog(title = "菜单管理", type = BusinessType.INSERT)
    public R<Void> create(@RequestBody SysMenu menu) {
        menuService.create(menu);
        return R.ok();
    }

    /** 修改菜单/按钮 */
    @PutMapping("/{id}")
    @RequiresPerm("system:menu:edit")
    @OperLog(title = "菜单管理", type = BusinessType.UPDATE)
    public R<Void> update(@PathVariable Long id, @RequestBody SysMenu menu) {
        menuService.update(id, menu);
        return R.ok();
    }

    /** 删除菜单/按钮 */
    @DeleteMapping("/{id}")
    @RequiresPerm("system:menu:remove")
    @OperLog(title = "菜单管理", type = BusinessType.DELETE)
    public R<Void> remove(@PathVariable Long id) {
        menuService.remove(id);
        return R.ok();
    }
}