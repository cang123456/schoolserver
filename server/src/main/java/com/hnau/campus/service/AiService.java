package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.Attendance;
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
 * AI 助手（规则式模拟，无需外部大模型服务）
 */
@Service
@RequiredArgsConstructor
public class AiService {

    private final AttendanceService attendanceService;
    private final GradeService gradeService;
    private final ClassroomService classroomService;

    /** 根据关键词匹配问题类型并生成中文建议 */
    public Map<String, Object> ask(String question) {
        String q = question == null ? "" : question.trim();
        LoginUser user = UserContext.get();
        String role = user == null ? "student" : user.role();

        String answer;
        if (q.isEmpty()) {
            answer = "你好，我是校园智能助手。你可以问我：\n· 我这周的考勤情况怎么样？\n· 我的成绩和绩点如何提升？\n· 今天有哪些空教室可以自习？\n· 请假流程应该怎么走？";
        } else if (containsAny(q, "考勤", "打卡", "出勤", "迟到", "签到", "签退")) {
            answer = attendanceAnswer(role);
        } else if (containsAny(q, "成绩", "绩点", "分数", "挂科", "补考")) {
            answer = gradeAnswer(role);
        } else if (containsAny(q, "空教室", "自习", "教室", "找座", "图书馆")) {
            answer = classroomAnswer();
        } else if (containsAny(q, "请假", "销假", "审批")) {
            answer = leaveAnswer(role);
        } else {
            answer = commonAnswer(role);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answer", answer);
        result.put("suggestions", suggestions());
        return result;
    }

    /** 推荐问题 */
    public List<String> suggestions() {
        List<String> list = new ArrayList<>();
        list.add("我这周的考勤情况怎么样？");
        list.add("我的绩点如何提升？");
        list.add("今天有哪些空教室可以自习？");
        list.add("请假流程是怎样的？");
        list.add("我有哪些待处理的事项？");
        return list;
    }

    /** 考勤类回答：学生给出个人本周统计，教师/管理员给出全校本周统计 */
    private String attendanceAnswer(String role) {
        StringBuilder sb = new StringBuilder();
        if ("student".equals(role)) {
            LocalDate today = LocalDate.now();
            LocalDate start = today.minusDays(6);
            List<Attendance> records = attendanceService.list(new LambdaQueryWrapper<Attendance>()
                    .eq(Attendance::getStudentId, UserContext.userId())
                    .eq(Attendance::getCheckType, "IN")
                    .ge(Attendance::getAttendDate, start)
                    .le(Attendance::getAttendDate, today));
            long normal = records.stream().filter(r -> "NORMAL".equals(r.getStatus())).count();
            long late = records.stream().filter(r -> "LATE".equals(r.getStatus())).count();
            long early = records.stream().filter(r -> "EARLY".equals(r.getStatus())).count();
            long absent = records.stream().filter(r -> "ABSENT".equals(r.getStatus())).count();
            long leave = records.stream().filter(r -> "LEAVE".equals(r.getStatus())).count();
            sb.append("本周（近 7 天）你的考勤统计如下：\n");
            sb.append("· 正常出勤 ").append(normal).append(" 次，迟到 ").append(late).append(" 次，早退 ")
                    .append(early).append(" 次\n");
            sb.append("· 缺勤 ").append(absent).append(" 次，请假 ").append(leave).append(" 次\n");
            sb.append("· 出勤率 ").append(rate(normal + late + early, records.size())).append("%\n");
            sb.append("建议：\n");
            sb.append("· 签到时间为 07:50-08:10，建议提前 10 分钟到教室，避免迟到；\n");
            sb.append("· 如遇突发情况无法到课，请提前在「请假申请」中提交材料；\n");
            sb.append("· 迟到累计会影响平时成绩，连续迟到将触发学业预警。");
        } else {
            LocalDate today = LocalDate.now();
            Map<String, Object> stat = attendanceService.statistics(today.minusDays(6), today, null, 1, 5);
            @SuppressWarnings("unchecked")
            Map<String, Object> summary = (Map<String, Object>) stat.get("summary");
            sb.append("全校近 7 天考勤统计如下：\n");
            sb.append("· 应出勤 ").append(summary.get("total")).append(" 人次，正常 ").append(summary.get("normal"))
                    .append(" 人次\n");
            sb.append("· 迟到 ").append(summary.get("late")).append(" 人次，缺勤 ").append(summary.get("absent"))
                    .append(" 人次，请假 ").append(summary.get("leave")).append(" 人次\n");
            sb.append("· 整体出勤率 ").append(summary.get("rate")).append("%\n");
            sb.append("建议：\n");
            sb.append("· 对缺勤、迟到集中的班级进行重点提醒；\n");
            sb.append("· 关注学业预警学生，及时与班主任沟通；\n");
            sb.append("· 可在考勤统计页切换日期区间查看班级维度对比。");
        }
        return sb.toString();
    }

    /** 成绩类回答 */
    private String gradeAnswer(String role) {
        StringBuilder sb = new StringBuilder();
        if ("student".equals(role)) {
            Map<String, Object> data = gradeService.myGrades();
            Map<?, ?> summary = (Map<?, ?>) data.get("summary");
            sb.append("你的成绩概况：\n");
            sb.append("· 平均分 ").append(summary.get("avgScore")).append(" 分\n");
            sb.append("· 平均绩点 ").append(summary.get("gpa")).append("\n");
            sb.append("· 已修学分 ").append(summary.get("totalCredit")).append("\n");
            sb.append("提升建议：\n");
            sb.append("· 优先补齐分数低于 70 分的课程，及格线附近的课程影响绩点最大；\n");
            sb.append("· 每天安排 1-2 小时复习专业核心课，如数据结构、操作系统；\n");
            sb.append("· 遇到连续两次不及格，及时联系学业导师制定补修计划。");
        } else {
            Map<String, Object> data = gradeService.analysis();
            long excellent = 0;
            long failed = 0;
            for (Object item : (List<?>) data.get("distribution")) {
                Map<?, ?> row = (Map<?, ?>) item;
                String name = String.valueOf(row.get("name"));
                long value = Long.parseLong(String.valueOf(row.get("value")));
                if ("90-100".equals(name)) {
                    excellent = value;
                }
                if ("<60".equals(name)) {
                    failed = value;
                }
            }
            sb.append("成绩总体情况：\n");
            sb.append("· 优秀（90 分以上）").append(excellent).append(" 条成绩记录\n");
            sb.append("· 不及格（60 分以下）").append(failed).append(" 条成绩记录\n");
            sb.append("管理建议：\n");
            sb.append("· 对不及格学生及时下达学业预警并安排帮扶；\n");
            sb.append("· 关注绩点趋势下滑的学期，分析课程难度与教学反馈；\n");
            sb.append("· 可在成绩分析页查看最近 4 个学期的均分与绩点走势。");
        }
        return sb.toString();
    }

    /** 空教室类回答 */
    private String classroomAnswer() {
        int weekday = LocalDate.now().getDayOfWeek().getValue();
        List<Map<String, Object>> rooms = classroomService.freeClassrooms(weekday, 1, 8, null);
        StringBuilder sb = new StringBuilder();
        sb.append("今天（星期").append(weekday).append("）第 1-8 节可用的空教室：\n");
        if (rooms.isEmpty()) {
            sb.append("· 暂无可用教室，建议前往图书馆自习\n");
        } else {
            int limit = Math.min(rooms.size(), 5);
            for (int i = 0; i < limit; i++) {
                Map<String, Object> room = rooms.get(i);
                sb.append("· ").append(room.get("building")).append(" ").append(room.get("roomNo"))
                        .append("（").append(room.get("roomType")).append("，可容纳 ")
                        .append(room.get("capacity")).append(" 人）\n");
            }
        }
        sb.append("建议：\n");
        sb.append("· 自习优先选择机房或多媒体教室，设备更齐全；\n");
        sb.append("· 晚间自习请留意教学楼 22:00 闭馆时间；\n");
        sb.append("· 可在「空教室查询」页按节次筛选更精确的教室。");
        return sb.toString();
    }

    /** 请假流程回答 */
    private String leaveAnswer(String role) {
        StringBuilder sb = new StringBuilder();
        if ("student".equals(role)) {
            sb.append("请假流程如下：\n");
            sb.append("· 第 1 步：进入「请假申请」页面，选择请假类型（事假/病假/公假/其他）；\n");
            sb.append("· 第 2 步：填写起止时间与具体事由，病假需上传医院证明；\n");
            sb.append("· 第 3 步：提交后状态为「待审批」，由班主任或辅导员审批；\n");
            sb.append("· 第 4 步：审批通过后自动同步考勤记录，返校后需及时销假。\n");
            sb.append("注意：请假天数超过 3 天需学院分管领导审批，请提前 1-2 天提交。");
        } else {
            sb.append("请假审批流程如下：\n");
            sb.append("· 进入「请假审批」页面可查看全部待审批申请；\n");
            sb.append("· 核对请假类型、起止时间与附件材料是否齐全；\n");
            sb.append("· 选择「通过」或「驳回」并填写审批意见，系统自动记录审批人与时间；\n");
            sb.append("· 审批通过的记录会自动同步到学生考勤统计中。");
        }
        return sb.toString();
    }

    /** 通用回答 */
    private String commonAnswer(String role) {
        StringBuilder sb = new StringBuilder();
        sb.append("我可以帮你解答考勤、成绩、教室与请假相关问题。\n");
        if ("student".equals(role)) {
            sb.append("作为学生，你可以：\n");
            sb.append("· 查看今日打卡状态与本月考勤明细；\n");
            sb.append("· 查询成绩、绩点与补考建议；\n");
            sb.append("· 提交请假申请并跟踪审批进度。");
        } else if ("teacher".equals(role)) {
            sb.append("作为教师，你可以：\n");
            sb.append("· 查看所带班级的考勤统计与异常学生；\n");
            sb.append("· 审批学生请假申请；\n");
            sb.append("· 录入与查看课程成绩。");
        } else {
            sb.append("作为管理员，你可以：\n");
            sb.append("· 查看全校考勤看板与趋势分析；\n");
            sb.append("· 维护学生、教师、班级与课程信息；\n");
            sb.append("· 发布通知公告并处理学业预警。");
        }
        return sb.toString();
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private double rate(long valid, long total) {
        if (total <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(valid * 100.0 / total).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}