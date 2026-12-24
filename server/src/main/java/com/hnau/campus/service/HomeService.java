package com.hnau.campus.service;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 学生首页聚合业务
 */
@Service
@RequiredArgsConstructor
public class HomeService {

    private final AttendanceService attendanceService;
    private final GradeService gradeService;
    private final MessageService messageService;
    private final WarningService warningService;

    /** 首页聚合数据：考勤、成绩、消息、预警 */
    public Map<String, Object> overview() {
        if (UserContext.userId() == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        Map<String, Object> month = attendanceService.myAttendance(YearMonth.now().toString());
        Map<?, ?> attendanceSummary = (Map<?, ?>) month.get("summary");
        Map<String, Object> today = attendanceService.today();

        Map<String, Object> grade = gradeService.myGrades();
        Map<?, ?> gradeSummary = (Map<?, ?>) grade.get("summary");

        Map<String, Object> warnings = warningService.myWarnings();

        Map<String, Object> attendance = new LinkedHashMap<>();
        attendance.put("rate", attendanceSummary.get("rate"));
        attendance.put("todayStatus", today.get("status"));
        attendance.put("monthNormal", attendanceSummary.get("normal"));
        attendance.put("monthLate", attendanceSummary.get("late"));

        Map<String, Object> gradeInfo = new LinkedHashMap<>();
        gradeInfo.put("avgScore", gradeSummary.get("avgScore"));
        gradeInfo.put("gpa", gradeSummary.get("gpa"));
        gradeInfo.put("credit", gradeSummary.get("totalCredit"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("attendance", attendance);
        result.put("grade", gradeInfo);
        result.put("unreadMessage", messageService.unreadCount());
        result.put("warningCount", warnings.get("total"));
        return result;
    }
}