package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.CheckDTO;
import com.hnau.campus.dto.FaceVerifyDTO;
import com.hnau.campus.entity.Attendance;
import com.hnau.campus.entity.AttendanceRule;
import com.hnau.campus.face.FaceCheckOutcome;
import com.hnau.campus.mapper.AttendanceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 考勤业务：记录管理、统计、学生打卡
 */
@Service
@RequiredArgsConstructor
public class AttendanceService extends ServiceImpl<AttendanceMapper, Attendance> {

    private final AttendanceRuleService ruleService;
    private final FaceService faceService;

    /** 考勤记录分页 */
    public IPage<Map<String, Object>> pageRecords(long page, long size, String keyword, String status,
                                                  LocalDate startDate, LocalDate endDate, Long courseId, Long classId) {
        return baseMapper.selectRecordPage(new Page<>(page, size), keyword, status, null, startDate, endDate, courseId, classId);
    }

    /** 新增考勤记录 */
    public void saveRecord(Attendance record) {
        if (record.getStudentId() == null) {
            throw new BizException("请选择学生");
        }
        if (record.getAttendDate() == null) {
            record.setAttendDate(LocalDate.now());
        }
        if (record.getCheckType() == null || record.getCheckType().isBlank()) {
            record.setCheckType("IN");
        }
        if (record.getStatus() == null || record.getStatus().isBlank()) {
            record.setStatus("NORMAL");
        }
        if (record.getCheckTime() == null) {
            record.setCheckTime(LocalDateTime.now());
        }
        record.setId(null);
        save(record);
    }

    /** 修改考勤记录 */
    public void updateRecord(Long id, Attendance record) {
        if (getById(id) == null) {
            throw new BizException("考勤记录不存在");
        }
        record.setId(id);
        updateById(record);
    }

    /** 删除考勤记录 */
    public void deleteRecord(Long id) {
        if (getById(id) == null) {
            throw new BizException("考勤记录不存在");
        }
        removeById(id);
    }

    /** 考勤统计：汇总 + 趋势 + 班级维度 + 分页明细 */
    public Map<String, Object> statistics(LocalDate startDate, LocalDate endDate, Long classId, long page, long size) {
        Map<String, Object> raw = baseMapper.statSummary(startDate, endDate, null, classId);
        long total = toLong(raw == null ? null : raw.get("total"));
        long normal = toLong(raw == null ? null : raw.get("normal"));
        long late = toLong(raw == null ? null : raw.get("late"));
        long early = toLong(raw == null ? null : raw.get("early"));
        long absent = toLong(raw == null ? null : raw.get("absent"));
        long leave = toLong(raw == null ? null : raw.get("leaveCount"));

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", total);
        summary.put("normal", normal);
        summary.put("late", late);
        summary.put("early", early);
        summary.put("absent", absent);
        summary.put("leave", leave);
        summary.put("rate", rate(normal + late + early, total));

        List<Map<String, Object>> byClass = new ArrayList<>();
        for (Map<String, Object> row : baseMapper.statByClass(startDate, endDate, classId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            long classTotal = toLong(row.get("total"));
            long classNormal = toLong(row.get("normal"));
            long classLate = toLong(row.get("late"));
            long classAbsent = toLong(row.get("absent"));
            long classEarly = toLong(row.get("early"));
            item.put("className", row.get("className"));
            item.put("total", classTotal);
            item.put("normal", classNormal);
            item.put("late", classLate);
            item.put("early", classEarly);
            item.put("absent", classAbsent);
            item.put("rate", rate(classNormal + classLate + classEarly, classTotal));
            byClass.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("trend", baseMapper.statByDate(startDate, endDate, classId));
        result.put("byClass", byClass);
        result.put("details", baseMapper.selectRecordPage(new Page<>(page, size), null, null, "IN", startDate, endDate, null, classId));
        return result;
    }

    /** 学生打卡：同一天同类型已存在则覆盖 */
    @Transactional
    public Map<String, Object> check(CheckDTO dto) {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        String type = dto == null || dto.checkType() == null ? "IN" : dto.checkType().trim().toUpperCase();
        if (!"IN".equals(type) && !"OUT".equals(type)) {
            throw new BizException("打卡类型只能是 IN 或 OUT");
        }
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        AttendanceRule rule = ruleService.currentRule();
        String location = dto.location() == null || dto.location().isBlank()
                ? (rule == null || rule.getAddress() == null ? "河南农业大学龙子湖校区" : rule.getAddress())
                : dto.location();
        // 人脸开关关闭时直接返回 disabled，不触碰任何采集参数，行为与未接入时一致
        FaceCheckOutcome face = faceService.verifyForCheck(user.id(),
                new FaceVerifyDTO(dto.imageUrl(), dto.livenessFrames(), null));

        String status = "NORMAL";
        if ("IN".equals(type) && rule != null && rule.getWorkStart() != null) {
            LocalDateTime deadline = LocalDateTime.of(today, rule.getWorkStart())
                    .plusMinutes(rule.getLateMinutes() == null ? 0 : rule.getLateMinutes());
            if (now.isAfter(deadline)) {
                status = "LATE";
            }
        } else if ("OUT".equals(type) && rule != null && rule.getWorkEnd() != null) {
            LocalDateTime allowTime = LocalDateTime.of(today, rule.getWorkEnd())
                    .minusMinutes(rule.getEarlyMinutes() == null ? 0 : rule.getEarlyMinutes());
            if (now.isBefore(allowTime)) {
                status = "EARLY";
            }
        }

        Attendance record = getOne(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getStudentId, user.id())
                .eq(Attendance::getAttendDate, today)
                .eq(Attendance::getCheckType, type)
                .orderByAsc(Attendance::getId)
                .last("LIMIT 1"), false);
        boolean overwrite = record != null;
        // 仅在核验通过时才允许覆盖当日记录，避免失败重试把已成功的打卡刷成降级记录
        if (overwrite && face.enabled() && !face.verified()) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", record.getId());
            result.put("checkTime", record.getCheckTime());
            result.put("status", record.getStatus());
            result.put("location", record.getLocation());
            result.put("message", "今日已打卡，本次人脸核验未通过，已保留原记录");
            putFace(result, face, dto.imageUrl());
            return result;
        }
        if (record == null) {
            record = new Attendance();
            record.setStudentId(user.id());
            record.setAttendDate(today);
            record.setCheckType(type);
        }
        record.setStatus(status);
        record.setCheckTime(now);
        record.setLocation(location);
        record.setDevice(device(type, face));
        if (face.enabled() && face.supplied()) {
            record.setPhotoUrl(dto.imageUrl());
            record.setFaceScore(percent(face.score()));
        }
        if (overwrite) {
            updateById(record);
        } else {
            save(record);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", record.getId());
        result.put("checkTime", record.getCheckTime());
        result.put("status", status);
        result.put("location", location);
        result.put("message", message(status, overwrite ? "覆盖" : "新增"));
        putFace(result, face, dto.imageUrl());
        return result;
    }

    /** 打卡设备标识：人脸开启且提交了采集帧时按核验结果区分正常与降级 */
    private String device(String type, FaceCheckOutcome face) {
        if (face.enabled() && face.supplied()) {
            return face.verified() ? "人脸打卡" : "人脸打卡(降级)";
        }
        return "IN".equals(type) ? "移动端定位签到" : "移动端定位签退";
    }

    /** 人脸相关字段只在开启时追加，关闭时响应结构与改造前逐字一致 */
    private void putFace(Map<String, Object> result, FaceCheckOutcome face, String photoUrl) {
        if (face == null || !face.enabled()) {
            return;
        }
        result.put("faceVerified", face.verified());
        result.put("faceDegraded", face.degraded());
        result.put("faceScore", percent(face.score()));
        result.put("photoUrl", photoUrl);
        if (face.message() != null) {
            result.put("faceMessage", face.message());
        }
    }

    /** 相似度转百分制（0-100），保留两位小数；负相似度按 0 计 */
    private Double percent(Double score) {
        if (score == null) {
            return null;
        }
        double clamped = Math.max(0.0, Math.min(1.0, score));
        return Math.round(clamped * 10_000) / 100.0;
    }

    /** 当前学生今日打卡状态 */
    public Map<String, Object> today() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        LocalDate today = LocalDate.now();
        List<Attendance> records = list(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getStudentId, user.id())
                .eq(Attendance::getAttendDate, today));
        Attendance in = find(records, "IN");
        Attendance out = find(records, "OUT");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("signedIn", in != null);
        result.put("signedOut", out != null);
        result.put("signInTime", in == null ? null : in.getCheckTime());
        result.put("signOutTime", out == null ? null : out.getCheckTime());
        result.put("status", in == null ? "UNSIGNED" : in.getStatus());
        result.put("reminder", in == null ? "今日尚未签到，请在 08:10 前完成签到"
                : ("LATE".equals(in.getStatus()) ? "今日已签到，但已迟到，请注意上课时间" : "今日签到正常，继续保持"));
        return result;
    }

    /** 当前学生指定月份的考勤明细与统计 */
    public Map<String, Object> myAttendance(String month) {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        YearMonth yearMonth;
        try {
            yearMonth = month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month.trim());
        } catch (Exception e) {
            throw new BizException("月份格式应为 yyyy-MM");
        }
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        List<Attendance> records = list(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getStudentId, user.id())
                .eq(Attendance::getCheckType, "IN")
                .ge(Attendance::getAttendDate, start)
                .le(Attendance::getAttendDate, end)
                .orderByAsc(Attendance::getAttendDate));

        int normal = 0;
        int late = 0;
        int early = 0;
        int absent = 0;
        int leave = 0;
        List<Map<String, Object>> days = new ArrayList<>();
        List<Map<String, Object>> trend = new ArrayList<>();
        for (Attendance record : records) {
            String status = record.getStatus() == null ? "NORMAL" : record.getStatus();
            switch (status) {
                case "LATE" -> late++;
                case "EARLY" -> early++;
                case "ABSENT" -> absent++;
                case "LEAVE" -> leave++;
                default -> normal++;
            }
            String date = record.getAttendDate() == null ? null : record.getAttendDate().toString();
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", date);
            day.put("status", status);
            days.add(day);

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", date);
            point.put("normal", "NORMAL".equals(status) ? 1 : 0);
            point.put("late", "LATE".equals(status) ? 1 : 0);
            trend.add(point);
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("normal", normal);
        summary.put("late", late);
        summary.put("early", early);
        summary.put("absent", absent);
        summary.put("leave", leave);
        summary.put("rate", rate(normal + late + early, records.size()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("days", days);
        result.put("trend", trend);
        return result;
    }

    /** 打卡方式列表 */
    public List<Map<String, Object>> checkinOptions() {
        List<Map<String, Object>> options = new ArrayList<>();
        options.add(option("定位签到", "LOCATION_IN", "location", "#409EFF"));
        options.add(option("考勤签到", "ATTENDANCE_IN", "clock", "#67C23A"));
        options.add(option("定位签退", "LOCATION_OUT", "position", "#E6A23C"));
        options.add(option("扫码签到", "QRCODE_IN", "scan", "#909399"));
        options.add(option("人脸签到", "FACE_IN", "face", "#F56C6C"));
        options.add(option("一键签到", "QUICK_IN", "quick", "#5B8FF9"));
        return options;
    }

    /** 打卡结果提示语 */
    private String message(String status, String action) {
        return switch (status) {
            case "LATE" -> "打卡成功（已覆盖当日记录），本次记为迟到";
            case "EARLY" -> "打卡成功（已覆盖当日记录），本次记为早退";
            default -> "打卡成功（已" + action + "当日记录）";
        };
    }

    private Map<String, Object> option(String name, String type, String icon, String color) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("type", type);
        item.put("icon", icon);
        item.put("color", color);
        return item;
    }

    private Attendance find(List<Attendance> records, String checkType) {
        return records.stream().filter(r -> checkType.equals(r.getCheckType())).findFirst().orElse(null);
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.longValue();
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0;
    }

    private double rate(long normalCount, long total) {
        if (total <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(normalCount * 100.0 / total)
                .setScale(1, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }
}