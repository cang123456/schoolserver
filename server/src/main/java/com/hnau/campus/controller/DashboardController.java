package com.hnau.campus.controller;

import com.hnau.campus.common.R;
import com.hnau.campus.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 数据看板接口
 */
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /** 看板概览 */
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(dashboardService.overview());
    }

    /** 考勤趋势 */
    @GetMapping("/trend")
    public R<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "7") Integer days) {
        return R.ok(dashboardService.trend(days));
    }

    /** 考勤状态分布 */
    @GetMapping("/distribution")
    public R<List<Map<String, Object>>> distribution() {
        return R.ok(dashboardService.distribution());
    }
}