package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.Grade;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 成绩数据访问
 */
public interface GradeMapper extends BaseMapper<Grade> {

    /** 成绩分页（联表带出学生、班级、课程） */
    @Select("<script>" +
            "SELECT g.id, g.student_id AS studentId, u.real_name AS studentName, u.student_no AS studentNo, " +
            "u.class_id AS classId, cl.class_name AS className, g.course_id AS courseId, " +
            "co.course_name AS courseName, co.credit, g.score, g.gpa, g.exam_type AS examType, g.semester " +
            "FROM t_grade g " +
            "LEFT JOIN sys_user u ON u.id = g.student_id " +
            "LEFT JOIN t_class cl ON cl.id = u.class_id " +
            "LEFT JOIN t_course co ON co.id = g.course_id " +
            "WHERE g.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (u.real_name LIKE CONCAT('%', #{keyword}, '%') OR u.student_no LIKE CONCAT('%', #{keyword}, '%') " +
            "OR co.course_name LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='semester != null and semester != \"\"'> AND g.semester = #{semester}</if>" +
            "<if test='courseId != null'> AND g.course_id = #{courseId}</if>" +
            "<if test='classId != null'> AND u.class_id = #{classId}</if>" +
            "<if test='studentId != null'> AND g.student_id = #{studentId}</if>" +
            " ORDER BY g.id ASC" +
            "</script>")
    IPage<Map<String, Object>> selectGradePage(IPage<Map<String, Object>> page,
                                               @Param("keyword") String keyword,
                                               @Param("semester") String semester,
                                               @Param("courseId") Long courseId,
                                               @Param("classId") Long classId,
                                               @Param("studentId") Long studentId);

    /** 某个学生的全部成绩 */
    @Select("SELECT g.id, g.student_id AS studentId, g.course_id AS courseId, co.course_name AS courseName, " +
            "co.credit, g.score, g.gpa, g.exam_type AS examType, g.semester " +
            "FROM t_grade g LEFT JOIN t_course co ON co.id = g.course_id " +
            "WHERE g.student_id = #{studentId} AND g.del_flag = 0 ORDER BY g.semester ASC, g.id ASC")
    List<Map<String, Object>> selectByStudent(@Param("studentId") Long studentId);

    /** 按学期聚合平均分与平均绩点 */
    @Select("<script>" +
            "SELECT g.semester AS term, ROUND(AVG(g.score), 1) AS avgScore, ROUND(AVG(g.gpa), 2) AS gpa " +
            "FROM t_grade g WHERE g.del_flag = 0 " +
            "<if test='studentId != null'> AND g.student_id = #{studentId}</if>" +
            " GROUP BY g.semester ORDER BY g.semester ASC" +
            "</script>")
    List<Map<String, Object>> statBySemester(@Param("studentId") Long studentId);

    /** 分数段分布（单行统计） */
    @Select("<script>" +
            "SELECT SUM(CASE WHEN g.score &gt;= 90 THEN 1 ELSE 0 END) AS s90, " +
            "SUM(CASE WHEN g.score &gt;= 80 AND g.score &lt; 90 THEN 1 ELSE 0 END) AS s80, " +
            "SUM(CASE WHEN g.score &gt;= 70 AND g.score &lt; 80 THEN 1 ELSE 0 END) AS s70, " +
            "SUM(CASE WHEN g.score &gt;= 60 AND g.score &lt; 70 THEN 1 ELSE 0 END) AS s60, " +
            "SUM(CASE WHEN g.score &lt; 60 THEN 1 ELSE 0 END) AS s00 " +
            "FROM t_grade g WHERE g.del_flag = 0 " +
            "<if test='studentId != null'> AND g.student_id = #{studentId}</if>" +
            "</script>")
    Map<String, Object> statDistribution(@Param("studentId") Long studentId);

    /** 按学生统计不及格门次与平均分（用于学业预警自动生成） */
    @Select("SELECT g.student_id AS studentId, COUNT(*) AS total, " +
            "SUM(CASE WHEN g.score < 60 THEN 1 ELSE 0 END) AS failCount, " +
            "ROUND(AVG(g.score), 1) AS avgScore, ROUND(AVG(g.gpa), 2) AS gpa " +
            "FROM t_grade g WHERE g.del_flag = 0 GROUP BY g.student_id")
    List<Map<String, Object>> statByStudent();
}