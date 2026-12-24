package com.hnau.campus.ai;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.service.AttendanceService;
import com.hnau.campus.service.ClassInfoService;
import com.hnau.campus.service.ClassroomService;
import com.hnau.campus.service.DashboardService;
import com.hnau.campus.service.GradeService;
import com.hnau.campus.service.LeaveService;
import com.hnau.campus.service.WarningService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * 只读数据工具注册表：把现有 Service 的查询能力暴露给编排器
 * <p>权限双重校验：① 注册时按角色限定可调用工具；② 工具内部一律复用带 UserContext 过滤的 Service 方法。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ToolRegistry {

    private static final Set<String> ALL = Set.of("admin", "teacher", "student");
    private static final Set<String> STAFF = Set.of("admin", "teacher");
    private static final Set<String> STUDENT = Set.of("student");

    private final AiProperties properties;

    private final AttendanceService attendanceService;

    private final GradeService gradeService;

    private final LeaveService leaveService;

    private final WarningService warningService;

    private final ClassroomService classroomService;

    private final ClassInfoService classInfoService;

    private final DashboardService dashboardService;

    /** 工具执行结果：名称、中文引用标签、数据 */
    public record ToolSnapshot(String name, String label, Object data) {
    }

    /** 工具定义：名称、引用标签、允许角色、执行器 */
    private record ToolDef(String name, String label, Set<String> roles, Function<Map<String, Object>, Object> executor) {
    }

    private final Map<String, ToolDef> tools = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        register("my_attendance", "我的本月考勤", STUDENT, this::myAttendance);
        register("attendance_stats", "考勤统计", STAFF, this::attendanceStats);
        register("my_grades", "我的成绩", STUDENT, this::myGrades);
        register("grade_analysis", "成绩分析", STAFF, this::gradeAnalysis);
        register("my_leaves", "我的请假记录", STUDENT, this::myLeaves);
        register("pending_leaves", "请假审批列表", STAFF, this::pendingLeaves);
        register("my_warnings", "我的学业预警", STUDENT, this::myWarnings);
        register("warning_list", "学业预警列表", STAFF, this::warningList);
        register("free_classrooms", "空教室", ALL, this::freeClassrooms);
        register("overview", "全校概览", STAFF, args -> dashboardService.overview());
    }

    private void register(String name, String label, Set<String> roles,
                          Function<Map<String, Object>, Object> executor) {
        tools.put(name, new ToolDef(name, label, roles, executor));
    }

    /** 工具是否对当前角色开放（含分类白名单） */
    public boolean allowed(String name, String role) {
        ToolDef def = tools.get(name);
        if (def == null || role == null) {
            return false;
        }
        if (!def.roles().contains(role)) {
            return false;
        }
        return properties.getAllowedTools().contains(category(name));
    }

    /** 执行工具，越权或失败返回 null 并在日志记录原因 */
    public ToolSnapshot invoke(String name, String role, Map<String, Object> args) {
        ToolDef def = tools.get(name);
        if (def == null || !allowed(name, role)) {
            log.warn("AI 工具被拒绝调用：tool={} role={}", name, role);
            return null;
        }
        try {
            Object data = def.executor().apply(args == null ? Map.of() : args);
            return new ToolSnapshot(name, def.label(), data);
        } catch (Exception e) {
            log.warn("AI 工具执行失败：tool={} reason={}", name, e.getMessage());
            return null;
        }
    }

    /** 工具分类，用于白名单开关 */
    private String category(String name) {
        if (name.contains("attendance") || "overview".equals(name)) {
            return "attendance";
        }
        if (name.contains("grade")) {
            return "grade";
        }
        if (name.contains("leave")) {
            return "leave";
        }
        if (name.contains("warning")) {
            return "warning";
        }
        return "classroom";
    }

    // ===================== 工具执行器（全部复用现有 Service，数据范围由 UserContext 决定） =====================

    private Object myAttendance(Map<String, Object> args) {
        return attendanceService.myAttendance(YearMonth.now().toString());
    }

    private Object attendanceStats(Map<String, Object> args) {
        int days = intArg(args, "days", 7);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        Long classId = resolveClassId(args.get("classKeyword"));
        Map<String, Object> stats = attendanceService.statistics(start, end, classId, 1, 3);
        trim(stats, "records", 3);
        trim(stats, "details", 3);
        return stats;
    }

    private Object myGrades(Map<String, Object> args) {
        return gradeService.myGrades();
    }

    private Object gradeAnalysis(Map<String, Object> args) {
        return gradeService.analysis();
    }

    private Object myLeaves(Map<String, Object> args) {
        return page(leaveService.myLeaves(1, 5, null));
    }

    private Object pendingLeaves(Map<String, Object> args) {
        return page(leaveService.pageLeaves(1, 5, null, null, null));
    }

    private Object myWarnings(Map<String, Object> args) {
        return warningService.myWarnings();
    }

    private Object warningList(Map<String, Object> args) {
        return page(warningService.pageWarnings(1, 5, null, null, null));
    }

    private Object freeClassrooms(Map<String, Object> args) {
        int weekday = intArg(args, "weekday", LocalDate.now().getDayOfWeek().getValue());
        int startSection = intArg(args, "startSection", 1);
        int endSection = intArg(args, "endSection", 8);
        List<Map<String, Object>> rooms = classroomService.freeClassrooms(weekday, startSection, endSection, null);
        return rooms.size() > 5 ? rooms.subList(0, 5) : rooms;
    }

    /** 分页结果压缩为 total + 前 5 条 */
    private Map<String, Object> page(IPage<Map<String, Object>> result) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", result.getTotal());
        List<Map<String, Object>> records = result.getRecords();
        data.put("records", records.size() > 5 ? records.subList(0, 5) : records);
        return data;
    }

    private void trim(Map<String, Object> data, String key, int limit) {
        Object value = data.get(key);
        if (value instanceof List<?> list && list.size() > limit) {
            data.put(key, list.subList(0, limit));
        }
    }

    /** 「计科2101班」→ 班级 ID，未匹配返回 null（统计全部） */
    private Long resolveClassId(Object keyword) {
        if (keyword == null) {
            return null;
        }
        String text = String.valueOf(keyword).trim();
        if (text.isEmpty() || "null".equals(text)) {
            return null;
        }
        for (Map<String, Object> item : classInfoService.options()) {
            Object name = item.get("className");
            if (name != null && String.valueOf(name).contains(text)) {
                Object id = item.get("id");
                if (id instanceof Number number) {
                    return number.longValue();
                }
            }
        }
        return null;
    }

    private int intArg(Map<String, Object> args, String key, int defaultValue) {
        Object value = args.get(key);
        return value instanceof Number number ? number.intValue() : defaultValue;
    }
}