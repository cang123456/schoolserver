package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.entity.SysOperLog;
import com.hnau.campus.service.OperLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询接口
 */
@RestController
@RequestMapping("/system/oper-log")
@RequiredArgsConstructor
public class SysOperLogController {

    private final OperLogService operLogService;

    /** 操作日志分页 */
    @GetMapping
    @RequiresPerm("system:operlog:list")
    public R<IPage<SysOperLog>> page(@RequestParam(defaultValue = "1") long page,
                                     @RequestParam(defaultValue = "10") long size,
                                     @RequestParam(required = false) String title,
                                     @RequestParam(required = false) String operName,
                                     @RequestParam(required = false) Integer status,
                                     @RequestParam(required = false) String businessType) {
        return R.ok(operLogService.page(page, size, title, operName, status, businessType));
    }
}