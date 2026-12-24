package com.hnau.campus.controller;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.entity.SysConfig;
import com.hnau.campus.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 参数配置接口：修改后立即生效，无需重启服务
 */
@RestController
@RequestMapping("/system/config")
@RequiredArgsConstructor
public class SysConfigController {

    private final ConfigService configService;

    /** 全部参数 */
    @GetMapping
    @RequiresPerm("system:config:list")
    public R<List<SysConfig>> list() {
        return R.ok(configService.list());
    }

    /** 修改参数值，如预警阈值、预警任务 cron */
    @PutMapping
    @RequiresPerm("system:config:edit")
    @OperLog(title = "参数配置", type = BusinessType.UPDATE)
    public R<Void> update(@RequestBody SysConfig config) {
        if (config == null || config.getConfigKey() == null || config.getConfigKey().isBlank()) {
            throw new BizException("参数键名不能为空");
        }
        if (config.getConfigValue() == null || config.getConfigValue().isBlank()) {
            throw new BizException("参数键值不能为空");
        }
        configService.update(config.getConfigKey().trim(), config.getConfigValue().trim());
        return R.ok();
    }
}