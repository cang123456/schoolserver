package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.HandleDTO;
import com.hnau.campus.entity.Warning;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.GradeMapper;
import com.hnau.campus.mapper.WarningMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学业预警业务
 */
@Service
@RequiredArgsConstructor
public class WarningService extends ServiceImpl<WarningMapper, Warning> {

    /** 考勤达标率阈值参数键 */
    private static final String KEY_THRESHOLD = "campus.warning.attendance-threshold";

    /** 预警最小样本数参数键 */
    private static final String KEY_SAMPLE_MIN = "campus.warning.sample-min";

    private final AttendanceMapper attendanceMapper;

    private final GradeMapper gradeMapper;

    private final MessageService messageService;

    private final ConfigService configService;

    /** 预警分页 */
    public IPage<Map<String, Object>> pageWarnings(long page, long size, String level, String status, String keyword) {
        return baseMapper.selectWarningPage(new Page<>(page, size), level, status, keyword, null);
    }

    /** 处理预警 */
    public void handle(Long id, HandleDTO dto) {
        Warning warning = getById(id);
        if (warning == null) {
            throw new BizException("预警记录不存在");
        }
        if ("HANDLED".equals(warning.getStatus())) {
            throw new BizException("该预警已处理");
        }
        warning.setStatus("HANDLED");
        warning.setHandleRemark(dto == null || dto.handleRemark() == null || dto.handleRemark().isBlank()
                ? "已处理" : dto.handleRemark());
        warning.setHandleTime(LocalDateTime.now());
        updateById(warning);
        messageService.send(warning.getStudentId(), "学业预警已处理",
                "你的" + warning.getWarningType() + "预警已由辅导员处理：" + warning.getHandleRemark(), "WARNING");
    }

    /**
     * 按规则自动生成学业预警
     * <p>考勤：近 30 天出勤率低于阈值（默认 80%）；成绩：存在不及格门次。同一学生同一类型本月只保留一条待处理预警。
     * 阈值与最小样本数取自参数配置，后台修改后即时生效。</p>
     *
     * @return 各类型新增数量
     */
    @Transactional
    public Map<String, Object> generate() {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(29);
        LocalDateTime monthStart = end.withDayOfMonth(1).atStartOfDay();
        DecimalFormat df = new DecimalFormat("0.0");
        double threshold = configService.getDouble(KEY_THRESHOLD, 80D);
        int sampleMin = configService.getInt(KEY_SAMPLE_MIN, 5);

        int attendanceCreated = 0;
        for (Map<String, Object> row : attendanceMapper.statByStudent(start, end)) {
            long total = toLong(row.get("total"));
            if (total < sampleMin) {
                continue;
            }
            long normal = toLong(row.get("normal"));
            long late = toLong(row.get("late"));
            long early = toLong(row.get("early"));
            long absent = toLong(row.get("absent"));
            double rate = (normal + late + early) * 100D / total;
            if (rate >= threshold) {
                continue;
            }
            String level = rate < 60 ? "HIGH" : rate < 70 ? "MEDIUM" : "LOW";
            String content = "近 30 天出勤率 " + df.format(rate) + "%，缺勤 " + absent
                    + " 次（迟到 " + late + " 次），低于 " + df.format(threshold) + "% 警戒线";
            attendanceCreated += createIfAbsent(toLong(row.get("studentId")), "考勤", level, content, monthStart);
        }

        int gradeCreated = 0;
        for (Map<String, Object> row : gradeMapper.statByStudent()) {
            long failCount = toLong(row.get("failCount"));
            if (failCount <= 0) {
                continue;
            }
            String level = failCount >= 3 ? "HIGH" : failCount == 2 ? "MEDIUM" : "LOW";
            String content = "当前有 " + failCount + " 门课程不及格，平均分 " + row.get("avgScore")
                    + "，请及时参加补考或重修";
            gradeCreated += createIfAbsent(toLong(row.get("studentId")), "成绩", level, content, monthStart);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("attendance", attendanceCreated);
        result.put("grade", gradeCreated);
        result.put("total", attendanceCreated + gradeCreated);
        result.put("generateTime", LocalDateTime.now());
        return result;
    }

    /** 本月无同类待处理预警时才新增，并推送站内消息 */
    private int createIfAbsent(Long studentId, String warningType, String level, String content,
                               LocalDateTime monthStart) {
        if (studentId == null) {
            return 0;
        }
        Long exists = baseMapper.selectCount(new LambdaQueryWrapper<Warning>()
                .eq(Warning::getStudentId, studentId)
                .eq(Warning::getWarningType, warningType)
                .eq(Warning::getStatus, "PENDING")
                .ge(Warning::getCreateTime, monthStart));
        if (exists != null && exists > 0) {
            return 0;
        }
        Warning warning = new Warning();
        warning.setStudentId(studentId);
        warning.setWarningType(warningType);
        warning.setLevel(level);
        warning.setContent(content);
        warning.setStatus("PENDING");
        save(warning);
        messageService.send(studentId, "学业预警提醒", content, "WARNING");
        return 1;
    }

    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /** 当前学生的预警与统计 */
    public Map<String, Object> myWarnings() {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        List<Map<String, Object>> rows = baseMapper.selectByStudent(userId);
        long high = rows.stream().filter(r -> "HIGH".equals(r.get("level"))).count();
        long medium = rows.stream().filter(r -> "MEDIUM".equals(r.get("level"))).count();
        long low = rows.stream().filter(r -> "LOW".equals(r.get("level"))).count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", rows);
        result.put("total", rows.size());
        result.put("high", high);
        result.put("medium", medium);
        result.put("low", low);
        return result;
    }
}