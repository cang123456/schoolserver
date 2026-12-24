package com.hnau.campus.config;

import com.hnau.campus.interceptor.AuthInterceptor;
import com.hnau.campus.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置：跨域 + 登录拦截器 + 上传文件静态映射
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    private final FileService fileService;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                // 登录、错误页、上传文件、健康检查、接口文档免鉴权
                .excludePathPatterns("/auth/login", "/auth/register", "/auth/classes", "/error", "/doc/**", "/files/**",
                        "/actuator/**", "/doc.html", "/webjars/**", "/v3/api-docs/**",
                        "/swagger-ui/**", "/swagger-resources/**", "/favicon.ico");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 上传的文件通过 /files/** 直接访问，与登录态解耦，便于 <img>/<a> 引用
        String location = "file:" + fileService.rootPath().toString().replace('\\', '/') + "/";
        registry.addResourceHandler("/files/**").addResourceLocations(location);
    }
}