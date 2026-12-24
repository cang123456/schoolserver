package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.ApproveDTO;
import com.hnau.campus.entity.Attendance;
import com.hnau.campus.entity.LeaveApply;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.LeaveApplyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 请假业务
 */
@Service
@RequiredArgsConstructor
public class LeaveService extends ServiceImpl<LeaveApplyMapper, LeaveApply> {

    private final AttendanceMapper attendanceMapper;

    private final MessageService messageService;

    /** 请假列表（学生仅能看到自己的记录） */
    public IPage<Map<String, Object>> pageLeaves(long page, long size, String status, String keyword, Long classId) {
        LoginUser user = UserContext.get();
        Long studentId = user != null && "student".equals(user.role()) ? user.id() : null;
        return baseMapper.selectLeavePage(new Page<>(page, size), status, keyword, classId, studentId);
    }

    /** 学生提交请假申请，天数按自然日计算 */
    public void submit(LeaveApply apply) {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (apply.getLeaveType() == null || apply.getLeaveType().isBlank()) {
            throw new BizException("请选择请假类型");
        }
        if (apply.getStartTime() == null || apply.getEndTime() == null) {
            throw new BizException("请选择请假起止时间");
        }
        if (!apply.getEndTime().isAfter(apply.getStartTime())) {
            throw new BizException("结束时间必须晚于开始时间");
        }
        long days = ChronoUnit.DAYS.between(apply.getStartTime().toLocalDate(),
                apply.getEndTime().toLocalDate()) + 1;
        apply.setId(null);
        apply.setStudentId(user.id());
        apply.setDays(BigDecimal.valueOf(days));
        apply.setStatus("PENDING");
        apply.setApproverId(null);
        apply.setApproveTime(null);
        apply.setApproveRemark(null);
        save(apply);
    }

    /** 审批请假 */
    public void approve(Long id, ApproveDTO dto) {
        LeaveApply apply = getById(id);
        if (apply == null) {
            throw new BizException("请假申请不存在");
        }
        String status = dto == null || dto.status() == null ? "" : dto.status().trim().toUpperCase();
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            throw new BizException("审批结果只能是 APPROVED 或 REJECTED");
        }
        if (!"PENDING".equals(apply.getStatus())) {
            throw new BizException("该申请已审批，无需重复操作");
        }
        apply.setStatus(status);
        apply.setApproveRemark(dto.approveRemark());
        apply.setApproverId(UserContext.userId());
        apply.setApproveTime(LocalDateTime.now());
        updateById(apply);

        // 审批通过后联动：把请假区间内的工作日考勤标记为「请假」
        int synced = 0;
        if ("APPROVED".equals(status)) {
            synced = syncAttendance(apply);
        }
        // 无论通过或驳回，都给提交人推送一条站内消息
        notifyStudent(apply, "APPROVED".equals(status), synced);
    }

    /**
     * 将请假区间内缺失的考勤补齐为 LEAVE，并将原有的缺勤记录改为 LEAVE
     *
     * @return 受影响的考勤天数
     */
    private int syncAttendance(LeaveApply apply) {
        String remark = "请假审批通过（" + apply.getLeaveType() + "），" + safe(apply.getReason());
        LocalDate start = apply.getStartTime().toLocalDate();
        LocalDate end = apply.getEndTime().toLocalDate();
        int affected = 0;
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            List<Attendance> records = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                    .eq(Attendance::getStudentId, apply.getStudentId())
                    .eq(Attendance::getAttendDate, date)
                    .eq(Attendance::getCheckType, "IN"));
            if (records.isEmpty()) {
                Attendance record = new Attendance();
                record.setStudentId(apply.getStudentId());
                record.setAttendDate(date);
                record.setCheckType("IN");
                record.setStatus("LEAVE");
                record.setCheckTime(date.atTime(8, 0));
                record.setLocation("请假审批通过");
                record.setDevice("系统自动");
                record.setRemark(remark);
                attendanceMapper.insert(record);
                affected++;
                continue;
            }
            for (Attendance record : records) {
                if ("ABSENT".equals(record.getStatus())) {
                    record.setStatus("LEAVE");
                    record.setRemark(remark);
                    attendanceMapper.updateById(record);
                    affected++;
                }
            }
        }
        return affected;
    }

    /**
     * 撤销请假申请：学生只能撤销本人的申请，管理员可代为撤销；已通过的申请会回滚自动补录的考勤
     *
     * @return 回滚的考勤记录数
     */
    public int cancel(Long id, String reason) {
        LeaveApply apply = getById(id);
        if (apply == null) {
            throw new BizException("请假申请不存在");
        }
        LoginUser user = UserContext.get();
        boolean admin = user != null && "admin".equals(user.role());
        if (!admin && (user == null || !apply.getStudentId().equals(user.id()))) {
            throw new BizException(403, "只能撤销本人的请假申请");
        }
        if ("CANCELLED".equals(apply.getStatus())) {
            throw new BizException("该申请已撤销");
        }
        if ("REJECTED".equals(apply.getStatus())) {
            throw new BizException("已驳回的申请无需撤销");
        }
        boolean approved = "APPROVED".equals(apply.getStatus());
        apply.setStatus("CANCELLED");
        apply.setApproveRemark(buildCancelRemark(apply.getApproveRemark(), reason));
        updateById(apply);

        int rolled = approved ? rollbackAttendance(apply) : 0;
        StringBuilder content = new StringBuilder("你提交的请假申请已撤销。");
        content.append("\n请假类型：").append(apply.getLeaveType());
        content.append("\n请假时间：").append(apply.getStartTime()).append(" ~ ").append(apply.getEndTime());
        if (rolled > 0) {
            content.append("\n已回滚 ").append(rolled).append(" 条请假考勤记录。");
        }
        content.append("\n撤销原因：").append(safe(reason));
        messageService.send(apply.getStudentId(), "请假撤销通知", content.toString(), "LEAVE");
        return rolled;
    }

    /** 撤销备注：保留原审批意见并追加撤销原因 */
    private String buildCancelRemark(String origin, String reason) {
        StringBuilder text = new StringBuilder();
        if (origin != null && !origin.isBlank()) {
            text.append(origin).append("；");
        }
        text.append("已撤销");
        if (reason != null && !reason.isBlank()) {
            text.append("：").append(reason.trim());
        }
        return text.toString();
    }

    /**
     * 回滚审批通过时写入的考勤：系统自动补录的直接删除，原先由缺勤改写的恢复为缺勤
     *
     * @return 受影响的考勤记录数
     */
    private int rollbackAttendance(LeaveApply apply) {
        LocalDate start = apply.getStartTime().toLocalDate();
        LocalDate end = apply.getEndTime().toLocalDate();
        int affected = 0;
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            List<Attendance> records = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                    .eq(Attendance::getStudentId, apply.getStudentId())
                    .eq(Attendance::getAttendDate, date)
                    .eq(Attendance::getCheckType, "IN"));
            for (Attendance record : records) {
                if (!"LEAVE".equals(record.getStatus())) {
                    continue;
                }
                if ("系统自动".equals(record.getDevice())) {
                    attendanceMapper.deleteById(record.getId());
                    affected++;
                } else if (record.getRemark() != null && record.getRemark().startsWith("请假审批通过")) {
                    record.setStatus("ABSENT");
                    record.setRemark("请假撤销，恢复缺勤");
                    attendanceMapper.updateById(record);
                    affected++;
                }
            }
        }
        return affected;
    }

    /** 审批结果站内消息 */
    private void notifyStudent(LeaveApply apply, boolean approved, int synced) {
        StringBuilder content = new StringBuilder();
        content.append(approved ? "你提交的请假申请已审批通过。" : "你提交的请假申请已被驳回。");
        content.append("\n请假类型：").append(apply.getLeaveType());
        content.append("\n请假时间：").append(apply.getStartTime()).append(" ~ ").append(apply.getEndTime());
        if (approved) {
            content.append("\n已同步 ").append(synced).append(" 天考勤记录为请假。");
        }
        content.append("\n审批意见：").append(safe(apply.getApproveRemark()));
        messageService.send(apply.getStudentId(), "请假审批结果", content.toString(), "LEAVE");
    }

    private String safe(String text) {
        return text == null || text.isBlank() ? "无" : text;
    }

    /** 当前学生请假记录 */
    public IPage<Map<String, Object>> myLeaves(long page, long size, String status) {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return baseMapper.selectLeavePage(new Page<>(page, size), status, null, null, userId);
    }

    /** 请假类型字典 */
    public List<Map<String, Object>> leaveTypes() {
        List<Map<String, Object>> types = new ArrayList<>();
        types.add(type("事假", "因个人事务需要请假的，按事假申请", "document", "#409EFF"));
        types.add(type("病假", "因病就医或休息的，需上传医院证明", "first-aid-kit", "#F56C6C"));
        types.add(type("公假", "参加学校或学院统一安排活动的，按公假申请", "flag", "#67C23A"));
        types.add(type("其他", "其他特殊情况的请假，需详细说明事由", "more", "#E6A23C"));
        return types;
    }

    private Map<String, Object> type(String name, String desc, String icon, String color) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("desc", desc);
        item.put("icon", icon);
        item.put("color", color);
        return item;
    }
}