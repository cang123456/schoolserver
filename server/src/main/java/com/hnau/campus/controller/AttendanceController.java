package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.dto.CheckDTO;
import com.hnau.campus.entity.Attendance;
import com.hnau.campus.entity.AttendanceRule;
import com.hnau.campus.service.AttendanceRuleService;
import com.hnau.campus.service.AttendanceService;
import com.hnau.campus.service.ExcelService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 考勤管理接口
 */
@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceRuleService attendanceRuleService;
    private final ExcelService excelService;

    /** 考勤记录分页 */
    @GetMapping("/records")
    public R<IPage<Map<String, Object>>> records(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long classId) {
        return R.ok(attendanceService.pageRecords(page, size, keyword, status, startDate, endDate, courseId, classId));
    }

    /** 新增考勤记录 */
    @OperLog(title = "考勤管理", type = BusinessType.INSERT)
    @PostMapping("/records")
    public R<Void> saveRecord(@RequestBody Attendance record) {
        attendanceService.saveRecord(record);
        return R.ok();
    }

    /** 修改考勤记录 */
    @OperLog(title = "考勤管理", type = BusinessType.UPDATE)
    @PutMapping("/records/{id}")
    public R<Void> updateRecord(@PathVariable Long id, @RequestBody Attendance record) {
        attendanceService.updateRecord(id, record);
        return R.ok();
    }

    /** 删除考勤记录 */
    @OperLog(title = "考勤管理", type = BusinessType.DELETE)
    @DeleteMapping("/records/{id}")
    public R<Void> deleteRecord(@PathVariable Long id) {
        attendanceService.deleteRecord(id);
        return R.ok();
    }

    /** 导出考勤记录 */
    @OperLog(title = "考勤管理", type = BusinessType.EXPORT)
    @GetMapping("/records/export")
    public void exportRecords(@RequestParam(required = false) String keyword,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String checkType,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                              @RequestParam(required = false) Long courseId,
                              @RequestParam(required = false) Long classId,
                              HttpServletResponse response) throws IOException {
        excelService.exportAttendance(response, keyword, status, checkType, startDate, endDate, courseId, classId);
    }

    /** 考勤统计 */
    @GetMapping("/statistics")
    public R<Map<String, Object>> statistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long classId,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return R.ok(attendanceService.statistics(startDate, endDate, classId, page, size));
    }

    /** 考勤规则列表 */
    @GetMapping("/rules")
    public R<List<AttendanceRule>> rules() {
        return R.ok(attendanceRuleService.listRules());
    }

    /** 更新考勤规则 */
    @OperLog(title = "考勤规则", type = BusinessType.UPDATE)
    @PutMapping("/rules/{id}")
    public R<Void> updateRule(@PathVariable Long id, @RequestBody AttendanceRule rule) {
        attendanceRuleService.updateRule(id, rule);
        return R.ok();
    }

    /** 学生打卡 */
    @PostMapping("/check")
    public R<Map<String, Object>> check(@RequestBody CheckDTO dto) {
        return R.ok(attendanceService.check(dto));
    }

    /** 今日打卡状态 */
    @GetMapping("/today")
    public R<Map<String, Object>> today() {
        return R.ok(attendanceService.today());
    }

    /** 我的月度考勤 */
    @GetMapping("/my")
    public R<Map<String, Object>> my(@RequestParam(required = false) String month) {
        return R.ok(attendanceService.myAttendance(month));
    }

    /** 打卡方式列表 */
    @GetMapping("/checkin-options")
    public R<List<Map<String, Object>>> checkinOptions() {
        return R.ok(attendanceService.checkinOptions());
    }
}