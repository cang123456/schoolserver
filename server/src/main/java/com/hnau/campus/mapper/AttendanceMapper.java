package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.Attendance;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 考勤数据访问
 */
public interface AttendanceMapper extends BaseMapper<Attendance> {

    /** 考勤记录分页（联表带出学生、班级、课程信息） */
    @Select("<script>" +
            "SELECT a.id, a.student_id AS studentId, u.real_name AS studentName, u.student_no AS studentNo, " +
            "u.class_id AS classId, cl.class_name AS className, a.course_id AS courseId, co.course_name AS courseName, " +
            "DATE_FORMAT(a.attend_date, '%Y-%m-%d') AS attendDate, a.check_type AS checkType, a.status, " +
            "DATE_FORMAT(a.check_time, '%Y-%m-%d %H:%i:%s') AS checkTime, a.location, a.device, " +
            "a.photo_url AS photoUrl, a.face_score AS faceScore, a.remark " +
            "FROM t_attendance a " +
            "LEFT JOIN sys_user u ON u.id = a.student_id " +
            "LEFT JOIN t_class cl ON cl.id = u.class_id " +
            "LEFT JOIN t_course co ON co.id = a.course_id " +
            "WHERE a.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%') " +
            "OR co.course_name LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='status != null and status != \"\"'> AND a.status = #{status}</if>" +
            "<if test='checkType != null and checkType != \"\"'> AND a.check_type = #{checkType}</if>" +
            "<if test='startDate != null'> AND a.attend_date &gt;= #{startDate}</if>" +
            "<if test='endDate != null'> AND a.attend_date &lt;= #{endDate}</if>" +
            "<if test='courseId != null'> AND a.course_id = #{courseId}</if>" +
            "<if test='classId != null'> AND u.class_id = #{classId}</if>" +
            " ORDER BY a.attend_date DESC, a.id DESC" +
            "</script>")
    IPage<Map<String, Object>> selectRecordPage(IPage<Map<String, Object>> page,
                                                @Param("keyword") String keyword,
                                                @Param("status") String status,
                                                @Param("checkType") String checkType,
                                                @Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate,
                                                @Param("courseId") Long courseId,
                                                @Param("classId") Long classId);

    /** 按日期汇总（仅统计签到记录） */
    @Select("<script>" +
            "SELECT DATE_FORMAT(a.attend_date, '%Y-%m-%d') AS date, " +
            "SUM(CASE WHEN a.status = 'NORMAL' THEN 1 ELSE 0 END) AS normal, " +
            "SUM(CASE WHEN a.status = 'LATE' THEN 1 ELSE 0 END) AS late, " +
            "SUM(CASE WHEN a.status = 'EARLY' THEN 1 ELSE 0 END) AS early, " +
            "SUM(CASE WHEN a.status = 'ABSENT' THEN 1 ELSE 0 END) AS absent, " +
            "SUM(CASE WHEN a.status = 'LEAVE' THEN 1 ELSE 0 END) AS leaveCount, " +
            "COUNT(*) AS total " +
            "FROM t_attendance a WHERE a.check_type = 'IN' AND a.del_flag = 0 " +
            "AND a.student_id IN (SELECT id FROM sys_user WHERE role = 'student') " +
            "<if test='startDate != null'> AND a.attend_date &gt;= #{startDate}</if>" +
            "<if test='endDate != null'> AND a.attend_date &lt;= #{endDate}</if>" +
            "<if test='classId != null'> AND a.student_id IN (SELECT id FROM sys_user WHERE class_id = #{classId})</if>" +
            " GROUP BY a.attend_date ORDER BY a.attend_date ASC" +
            "</script>")
    List<Map<String, Object>> statByDate(@Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate,
                                         @Param("classId") Long classId);

    /** 按班级汇总 */
    @Select("<script>" +
            "SELECT cl.class_name AS className, COUNT(*) AS total, " +
            "SUM(CASE WHEN a.status = 'NORMAL' THEN 1 ELSE 0 END) AS normal, " +
            "SUM(CASE WHEN a.status = 'LATE' THEN 1 ELSE 0 END) AS late, " +
            "SUM(CASE WHEN a.status = 'EARLY' THEN 1 ELSE 0 END) AS early, " +
            "SUM(CASE WHEN a.status = 'ABSENT' THEN 1 ELSE 0 END) AS absent " +
            "FROM t_attendance a " +
            "LEFT JOIN sys_user u ON u.id = a.student_id " +
            "LEFT JOIN t_class cl ON cl.id = u.class_id " +
            "WHERE a.check_type = 'IN' AND a.del_flag = 0 AND u.role = 'student' " +
            "<if test='startDate != null'> AND a.attend_date &gt;= #{startDate}</if>" +
            "<if test='endDate != null'> AND a.attend_date &lt;= #{endDate}</if>" +
            "<if test='classId != null'> AND u.class_id = #{classId}</if>" +
            " GROUP BY cl.class_name ORDER BY total DESC" +
            "</script>")
    List<Map<String, Object>> statByClass(@Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate,
                                          @Param("classId") Long classId);

    /** 状态汇总（单行） */
    @Select("<script>" +
            "SELECT COUNT(*) AS total, " +
            "SUM(CASE WHEN status = 'NORMAL' THEN 1 ELSE 0 END) AS normal, " +
            "SUM(CASE WHEN status = 'LATE' THEN 1 ELSE 0 END) AS late, " +
            "SUM(CASE WHEN status = 'EARLY' THEN 1 ELSE 0 END) AS early, " +
            "SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) AS absent, " +
            "SUM(CASE WHEN status = 'LEAVE' THEN 1 ELSE 0 END) AS leaveCount " +
            "FROM t_attendance WHERE check_type = 'IN' AND del_flag = 0 " +
            "AND student_id IN (SELECT id FROM sys_user WHERE role = 'student') " +
            "<if test='startDate != null'> AND attend_date &gt;= #{startDate}</if>" +
            "<if test='endDate != null'> AND attend_date &lt;= #{endDate}</if>" +
            "<if test='studentId != null'> AND student_id = #{studentId}</if>" +
            "<if test='classId != null'> AND student_id IN (SELECT id FROM sys_user WHERE class_id = #{classId})</if>" +
            "</script>")
    Map<String, Object> statSummary(@Param("startDate") LocalDate startDate,
                                    @Param("endDate") LocalDate endDate,
                                    @Param("studentId") Long studentId,
                                    @Param("classId") Long classId);

    /** 按学生汇总出勤情况（用于学业预警自动生成） */
    @Select("<script>" +
            "SELECT a.student_id AS studentId, COUNT(*) AS total, " +
            "SUM(CASE WHEN a.status = 'NORMAL' THEN 1 ELSE 0 END) AS normal, " +
            "SUM(CASE WHEN a.status = 'LATE' THEN 1 ELSE 0 END) AS late, " +
            "SUM(CASE WHEN a.status = 'EARLY' THEN 1 ELSE 0 END) AS early, " +
            "SUM(CASE WHEN a.status = 'ABSENT' THEN 1 ELSE 0 END) AS absent, " +
            "SUM(CASE WHEN a.status = 'LEAVE' THEN 1 ELSE 0 END) AS leaveCount " +
            "FROM t_attendance a WHERE a.check_type = 'IN' AND a.del_flag = 0 " +
            "AND a.student_id IN (SELECT id FROM sys_user WHERE role = 'student') " +
            "<if test='startDate != null'> AND a.attend_date &gt;= #{startDate}</if>" +
            "<if test='endDate != null'> AND a.attend_date &lt;= #{endDate}</if>" +
            " GROUP BY a.student_id" +
            "</script>")
    List<Map<String, Object>> statByStudent(@Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate);
}