package com.hnau.campus.controller;

import com.hnau.campus.common.R;
import com.hnau.campus.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 首页聚合接口
 */
@RestController
@RequestMapping("/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    /** 学生首页聚合数据 */
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(homeService.overview());
    }
}