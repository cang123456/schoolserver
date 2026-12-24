package com.hnau.campus.config;

import com.hnau.campus.util.PasswordUtil;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 密码存储策略配置：plain-password=true 时明文存储，false 时 BCrypt
 */
@Configuration
public class PasswordConfig {

    @Value("${campus.security.plain-password:false}")
    private boolean plainPassword;

    @PostConstruct
    public void init() {
        PasswordUtil.setPlainMode(plainPassword);
    }
}
