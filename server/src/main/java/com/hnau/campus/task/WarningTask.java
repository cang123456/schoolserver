package com.hnau.campus.task;

import com.hnau.campus.service.WarningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 学业预警定时任务：每天凌晨 2 点按考勤与成绩规则自动生成预警
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WarningTask {

    private final WarningService warningService;

    /** 任务表达式可通过 campus.warning.cron 覆盖（环境变量 CAMPUS_WARNING_CRON） */
    @Scheduled(cron = "${campus.warning.cron:0 0 2 * * ?}")
    public void generateDaily() {
        Map<String, Object> result = warningService.generate();
        log.info("学业预警自动生成完成：考勤 {} 条，成绩 {} 条", result.get("attendance"), result.get("grade"));
    }
}