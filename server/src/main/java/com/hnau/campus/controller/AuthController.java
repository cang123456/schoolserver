package com.hnau.campus.controller;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.R;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.LoginDTO;
import com.hnau.campus.dto.PasswordDTO;
import com.hnau.campus.dto.RegisterDTO;
import com.hnau.campus.service.PermissionService;
import com.hnau.campus.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 认证相关接口
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    private final PermissionService permissionService;

    /** 当前角色的菜单树，前端据此动态注册路由 */
    @GetMapping("/menus")
    public R<List<Map<String, Object>>> menus() {
        return R.ok(permissionService.menuTree(currentRole()));
    }

    /** 当前角色的权限标识集合，供 v-permi 指令与按钮显隐使用 */
    @GetMapping("/perms")
    public R<Set<String>> perms() {
        return R.ok(permissionService.perms(currentRole()));
    }

    /** 登录 */
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody LoginDTO dto) {
        return R.ok(userService.login(dto));
    }

    /** 学生自助注册 */
    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody RegisterDTO dto) {
        return R.ok(userService.register(dto));
    }

    /** 注册页可选班级列表（免登录） */
    @GetMapping("/classes")
    public R<List<Map<String, Object>>> classes() {
        return R.ok(userService.registerClasses());
    }

    /** 当前登录用户信息 */
    @GetMapping("/info")
    public R<Map<String, Object>> info() {
        return R.ok(userService.currentInfo());
    }

    /** 退出登录 */
    @PostMapping("/logout")
    public R<Void> logout() {
        return R.ok();
    }

    /** 修改密码 */
    @PutMapping("/password")
    public R<Void> password(@RequestBody PasswordDTO dto) {
        userService.changePassword(dto);
        return R.ok();
    }

    /** 当前登录角色标识 */
    private String currentRole() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return user.role();
    }
}