package com.hnau.campus;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 河南农大智慧考勤与校园服务系统 - 启动类
 */
@EnableScheduling
@SpringBootApplication
@MapperScan("com.hnau.campus.mapper")
public class CampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusApplication.class, args);
    }
}