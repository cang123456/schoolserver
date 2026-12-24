package com.hnau.campus.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 接口文档分组配置。
 *
 * <p>springdoc 的 UI 模块与 Boot 3.2.5（Spring 6.1）不兼容（依赖 Spring 6.2 的
 * LiteWebJarsResourceResolver），因此只引入 springdoc-openapi-starter-webmvc-api 提供
 * /v3/api-docs；knife4j 的 /doc.html 启动时会请求 /v3/api-docs/swagger-config，
 * 这里补一个最小实现，返回唯一分组指向 /api/v3/api-docs。</p>
 */
@RestController
@RequestMapping("/v3/api-docs")
public class ApiDocController {

    @GetMapping("/swagger-config")
    public Map<String, Object> swaggerConfig() {
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("name", "校园服务");
        group.put("url", "/api/v3/api-docs");
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("configUrl", "/api/v3/api-docs/swagger-config");
        config.put("urls", List.of(group));
        return config;
    }
}