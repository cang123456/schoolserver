package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.AttendanceRule;
import com.hnau.campus.mapper.AttendanceRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 考勤规则业务
 */
@Service
@RequiredArgsConstructor
public class AttendanceRuleService extends ServiceImpl<AttendanceRuleMapper, AttendanceRule> {

    /** 默认上课时间参数键 */
    private static final String KEY_WORK_START = "campus.attendance.work-start";

    private final ConfigService configService;

    /** 规则列表 */
    public List<AttendanceRule> listRules() {
        return list(new LambdaQueryWrapper<AttendanceRule>().orderByAsc(AttendanceRule::getId));
    }

    /** 更新规则 */
    public void updateRule(Long id, AttendanceRule rule) {
        if (getById(id) == null) {
            throw new BizException("考勤规则不存在");
        }
        rule.setId(id);
        updateById(rule);
    }

    /** 获取当前启用的规则；未配置时按参数配置的默认上课时间兜底 */
    public AttendanceRule currentRule() {
        AttendanceRule rule = getOne(new LambdaQueryWrapper<AttendanceRule>()
                .eq(AttendanceRule::getEnable, 1)
                .orderByAsc(AttendanceRule::getId)
                .last("LIMIT 1"), false);
        if (rule != null) {
            return rule;
        }
        return defaultRule();
    }

    /** 无启用规则时的兜底规则：上课时间取参数配置，不设迟到/早退宽限 */
    private AttendanceRule defaultRule() {
        AttendanceRule rule = new AttendanceRule();
        rule.setRuleName("默认规则");
        rule.setWorkStart(parseTime(configService.get(KEY_WORK_START, "08:00")));
        rule.setLateMinutes(0);
        rule.setEarlyMinutes(0);
        return rule;
    }

    private LocalTime parseTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(text.trim().length() == 5 ? text.trim() + ":00" : text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}