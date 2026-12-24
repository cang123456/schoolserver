package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.entity.LeaveApply;
import com.hnau.campus.entity.User;
import com.hnau.campus.entity.Warning;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.LeaveApplyMapper;
import com.hnau.campus.mapper.WarningMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据看板业务
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserService userService;
    private final ClassInfoService classInfoService;
    private final AttendanceMapper attendanceMapper;
    private final LeaveApplyMapper leaveApplyMapper;
    private final WarningMapper warningMapper;

    /** 看板概览 */
    public Map<String, Object> overview() {
        long studentCount = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, "student"));
        long teacherCount = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, "teacher"));
        long classCount = classInfoService.count();

        LocalDate today = LocalDate.now();
        Map<String, Object> todayStat = attendanceMapper.statSummary(today, today, null, null);
        long todayCheckCount = toLong(todayStat == null ? null : todayStat.get("total"));
        long normal = toLong(todayStat == null ? null : todayStat.get("normal"));

        Long leavePending = leaveApplyMapper.selectCount(new LambdaQueryWrapper<LeaveApply>()
                .eq(LeaveApply::getStatus, "PENDING"));
        Long warningCount = warningMapper.selectCount(new LambdaQueryWrapper<Warning>()
                .eq(Warning::getStatus, "PENDING"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentCount", studentCount);
        result.put("teacherCount", teacherCount);
        result.put("classCount", classCount);
        result.put("todayCheckCount", todayCheckCount);
        result.put("attendanceRate", rate(normal, todayCheckCount));
        result.put("leavePending", leavePending == null ? 0 : leavePending);
        result.put("warningCount", warningCount == null ? 0 : warningCount);
        return result;
    }

    /** 近 N 天考勤趋势 */
    public List<Map<String, Object>> trend(Integer days) {
        int span = days == null || days <= 0 ? 7 : Math.min(days, 30);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(span - 1L);

        Map<String, Map<String, Object>> cache = new LinkedHashMap<>();
        for (Map<String, Object> row : attendanceMapper.statByDate(start, end, null)) {
            cache.put(String.valueOf(row.get("date")), row);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < span; i++) {
            LocalDate date = start.plusDays(i);
            Map<String, Object> row = cache.get(date.toString());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date.toString());
            item.put("normal", toLong(row == null ? null : row.get("normal")));
            item.put("late", toLong(row == null ? null : row.get("late")));
            item.put("absent", toLong(row == null ? null : row.get("absent")));
            result.add(item);
        }
        return result;
    }

    /** 考勤状态分布 */
    public List<Map<String, Object>> distribution() {
        Map<String, Object> raw = attendanceMapper.statSummary(null, null, null, null);
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(item("正常出勤", toLong(raw == null ? null : raw.get("normal"))));
        result.add(item("迟到", toLong(raw == null ? null : raw.get("late"))));
        result.add(item("早退", toLong(raw == null ? null : raw.get("early"))));
        result.add(item("缺勤", toLong(raw == null ? null : raw.get("absent"))));
        result.add(item("请假", toLong(raw == null ? null : raw.get("leaveCount"))));
        return result;
    }

    private Map<String, Object> item(String name, long value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0;
    }

    private double rate(long normal, long total) {
        if (total <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(normal * 100.0 / total)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}