package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 用户数据访问
 */
public interface UserMapper extends BaseMapper<User> {

    /** 学生分页（联表带出班级名称） */
    @Select("<script>" +
            "SELECT u.id, u.username, u.real_name AS realName, u.gender, u.student_no AS studentNo, " +
            "u.class_id AS classId, c.class_name AS className, u.college, u.major, u.phone, u.email, u.status, " +
            "DATE_FORMAT(u.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM sys_user u LEFT JOIN t_class c ON c.id = u.class_id " +
            "WHERE u.role = 'student' AND u.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%') " +
            "OR u.username LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='classId != null'> AND u.class_id = #{classId}</if>" +
            " ORDER BY u.id ASC" +
            "</script>")
    IPage<Map<String, Object>> selectStudentPage(IPage<Map<String, Object>> page,
                                                 @Param("keyword") String keyword,
                                                 @Param("classId") Long classId);

    /** 教师分页 */
    @Select("<script>" +
            "SELECT u.id, u.username, u.real_name AS realName, u.gender, u.student_no AS teacherNo, " +
            "u.title, u.college, u.phone, u.email, u.status, " +
            "DATE_FORMAT(u.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM sys_user u " +
            "WHERE u.role = 'teacher' AND u.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%') " +
            "OR u.college LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            " ORDER BY u.id ASC" +
            "</script>")
    IPage<Map<String, Object>> selectTeacherPage(IPage<Map<String, Object>> page,
                                                 @Param("keyword") String keyword);

    /** 单个用户详情（含班级名称），不含密码 */
    @Select("SELECT u.id, u.username, u.real_name AS realName, u.role, u.gender, u.phone, u.email, u.avatar, " +
            "u.college, u.major, u.class_id AS classId, u.student_no AS studentNo, u.title, u.status, " +
            "c.class_name AS className " +
            "FROM sys_user u LEFT JOIN t_class c ON c.id = u.class_id WHERE u.id = #{id} AND u.del_flag = 0")
    Map<String, Object> selectUserDetail(@Param("id") Long id);
}