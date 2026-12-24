package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.entity.SysLoginLog;
import com.hnau.campus.service.LoginLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 日志查询接口（登录日志；操作日志见 OperLogController）
 */
@RestController
@RequestMapping("/system/login-log")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final LoginLogService loginLogService;

    /** 登录日志分页 */
    @GetMapping
    @RequiresPerm("system:loginlog:list")
    public R<IPage<SysLoginLog>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String username,
                                      @RequestParam(required = false) Integer status) {
        return R.ok(loginLogService.page(page, size, username, status));
    }
}