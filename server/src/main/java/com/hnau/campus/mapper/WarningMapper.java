package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.Warning;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 学业预警数据访问
 */
public interface WarningMapper extends BaseMapper<Warning> {

    /** 预警分页（联表带出学生与班级） */
    @Select("<script>" +
            "SELECT w.id, w.student_id AS studentId, u.real_name AS studentName, u.student_no AS studentNo, " +
            "u.class_id AS classId, cl.class_name AS className, w.warning_type AS warningType, w.level, w.content, " +
            "w.status, w.handle_remark AS handleRemark, DATE_FORMAT(w.handle_time, '%Y-%m-%d %H:%i:%s') AS handleTime, " +
            "DATE_FORMAT(w.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM t_warning w " +
            "LEFT JOIN sys_user u ON u.id = w.student_id " +
            "LEFT JOIN t_class cl ON cl.id = u.class_id " +
            "WHERE w.del_flag = 0 " +
            "<if test='level != null and level != \"\"'> AND w.level = #{level}</if>" +
            "<if test='status != null and status != \"\"'> AND w.status = #{status}</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='studentId != null'> AND w.student_id = #{studentId}</if>" +
            " ORDER BY w.create_time DESC, w.id DESC" +
            "</script>")
    IPage<Map<String, Object>> selectWarningPage(IPage<Map<String, Object>> page,
                                                 @Param("level") String level,
                                                 @Param("status") String status,
                                                 @Param("keyword") String keyword,
                                                 @Param("studentId") Long studentId);

    /** 某个学生的预警列表 */
    @Select("SELECT w.id, w.warning_type AS warningType, w.level, w.content, w.status, " +
            "w.handle_remark AS handleRemark, DATE_FORMAT(w.handle_time, '%Y-%m-%d %H:%i:%s') AS handleTime, " +
            "DATE_FORMAT(w.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM t_warning w WHERE w.student_id = #{studentId} AND w.del_flag = 0 ORDER BY w.create_time DESC")
    List<Map<String, Object>> selectByStudent(@Param("studentId") Long studentId);
}