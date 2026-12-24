package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.LeaveApply;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 请假申请数据访问
 */
public interface LeaveApplyMapper extends BaseMapper<LeaveApply> {

    /** 请假列表分页（联表带出学生、班级、审批人） */
    @Select("<script>" +
            "SELECT l.id, l.student_id AS studentId, u.real_name AS studentName, u.student_no AS studentNo, " +
            "u.class_id AS classId, cl.class_name AS className, l.leave_type AS leaveType, l.reason, " +
            "DATE_FORMAT(l.start_time, '%Y-%m-%d %H:%i:%s') AS startTime, " +
            "DATE_FORMAT(l.end_time, '%Y-%m-%d %H:%i:%s') AS endTime, l.days, l.attachment, l.status, " +
            "a.real_name AS approverName, DATE_FORMAT(l.approve_time, '%Y-%m-%d %H:%i:%s') AS approveTime, " +
            "l.approve_remark AS approveRemark, DATE_FORMAT(l.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM t_leave l " +
            "LEFT JOIN sys_user u ON u.id = l.student_id " +
            "LEFT JOIN t_class cl ON cl.id = u.class_id " +
            "LEFT JOIN sys_user a ON a.id = l.approver_id " +
            "WHERE l.del_flag = 0 " +
            "<if test='status != null and status != \"\"'> AND l.status = #{status}</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%') " +
            "OR l.reason LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='classId != null'> AND u.class_id = #{classId}</if>" +
            "<if test='studentId != null'> AND l.student_id = #{studentId}</if>" +
            " ORDER BY l.create_time DESC, l.id DESC" +
            "</script>")
    IPage<Map<String, Object>> selectLeavePage(IPage<Map<String, Object>> page,
                                               @Param("status") String status,
                                               @Param("keyword") String keyword,
                                               @Param("classId") Long classId,
                                               @Param("studentId") Long studentId);
}