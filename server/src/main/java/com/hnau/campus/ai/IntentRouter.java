package com.hnau.campus.ai;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 意图路由：用关键词 + 角色把问题映射到 0~2 个只读工具
 * <p>不依赖模型的 function calling，模型不支持 tool_calls 时同样可用（预取数据注入）。</p>
 */
@Component
public class IntentRouter {

    private static final Pattern DAYS = Pattern.compile("(\\d{1,2})\\s*(天|日)");

    private static final Pattern CLASS = Pattern.compile("([0-9]{1,2}|[\\u4e00-\\u9fa5]{2,6}[0-9]{2,4})班");

    private static final Pattern WEEKDAY = Pattern.compile("(周|星期)([一二三四五六日天1-7])");

    /**
     * 路由结果
     *
     * @param intent 命中的意图名，用于日志
     * @param tools  需要预取的工具名
     * @param args   工具入参（天数、班级关键词、星期、节次）
     */
    public record Route(String intent, List<String> tools, Map<String, Object> args) {
    }

    public Route route(String question, String role) {
        return route(question, role, null);
    }

    /**
     * 带上下文的意图路由：追问（如「那软件2301班呢？」）继承上一问的意图关键词
     */
    public Route route(String question, String role, String context) {
        String q = question == null ? "" : question;
        String merged = context != null && !context.isBlank() && q.length() <= 16
                ? context + " " + q : q;
        boolean student = "student".equals(role);
        List<String> tools = new ArrayList<>();
        String intent = "common";

        if (containsAny(merged, "考勤", "打卡", "出勤", "迟到", "早退", "缺勤", "签到", "签退", "旷课")) {
            intent = "attendance";
            tools.add(student ? "my_attendance" : "attendance_stats");
        }
        if (containsAny(merged, "成绩", "绩点", "分数", "挂科", "补考", "排名")) {
            intent = "grade";
            tools.add(student ? "my_grades" : "grade_analysis");
        }
        if (containsAny(merged, "请假", "销假", "审批", "病假", "事假")) {
            intent = "leave";
            tools.add(student ? "my_leaves" : "pending_leaves");
        }
        if (containsAny(merged, "预警", "学业警告", "帮扶")) {
            intent = "warning";
            tools.add(student ? "my_warnings" : "warning_list");
        }
        if (containsAny(merged, "空教室", "自习", "教室", "找座", "图书馆")) {
            intent = "classroom";
            tools.add("free_classrooms");
        }
        if (tools.isEmpty()) {
            intent = "summary";
            tools.add(student ? "my_attendance" : "overview");
        }

        Map<String, Object> args = new LinkedHashMap<>();
        args.put("days", matchDays(q.contains("天") ? q : merged));
        String classKeyword = matchClass(q);
        args.put("classKeyword", classKeyword != null ? classKeyword : matchClass(merged));
        args.put("weekday", matchWeekday(q));
        args.put("startSection", 1);
        args.put("endSection", 8);
        return new Route(intent, tools.subList(0, Math.min(tools.size(), 2)), args);
    }

    /** 提取「近 7 天」中的天数，默认 7，限制 1~30 */
    private int matchDays(String q) {
        Matcher matcher = DAYS.matcher(q);
        if (matcher.find()) {
            int days = Integer.parseInt(matcher.group(1));
            if (days >= 1 && days <= 30) {
                return days;
            }
        }
        return 7;
    }

    /** 提取「3 班」「计科2101班」中的班级关键词 */
    private String matchClass(String q) {
        Matcher matcher = CLASS.matcher(q);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /** 提取星期：今天 / 明天 / 周三 / 星期三，默认今天 */
    private int matchWeekday(String q) {
        if (q.contains("明天")) {
            return LocalDate.now().plusDays(1).getDayOfWeek().getValue();
        }
        if (q.contains("昨天")) {
            return LocalDate.now().minusDays(1).getDayOfWeek().getValue();
        }
        Matcher matcher = WEEKDAY.matcher(q);
        if (matcher.find()) {
            String value = matcher.group(2);
            int index = "一二三四五六日天".indexOf(value);
            if (index >= 0) {
                return index + 1;
            }
            if (value.matches("[1-7]")) {
                return Integer.parseInt(value);
            }
        }
        return LocalDate.now().getDayOfWeek().getValue();
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}