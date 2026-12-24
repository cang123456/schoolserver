package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.Course;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 课程数据访问
 */
public interface CourseMapper extends BaseMapper<Course> {

    /** 课程分页（带出教师姓名、班级名称） */
    @Select("<script>" +
            "SELECT co.id, co.course_code AS courseCode, co.course_name AS courseName, co.teacher_id AS teacherId, " +
            "t.real_name AS teacherName, co.class_id AS classId, cl.class_name AS className, co.credit, co.semester, " +
            "co.weekday, co.start_section AS startSection, co.end_section AS endSection, co.classroom, " +
            "DATE_FORMAT(co.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM t_course co " +
            "LEFT JOIN sys_user t ON t.id = co.teacher_id " +
            "LEFT JOIN t_class cl ON cl.id = co.class_id " +
            "WHERE co.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (co.course_name LIKE CONCAT('%', #{keyword}, '%') OR co.course_code LIKE CONCAT('%', #{keyword}, '%') " +
            "OR t.real_name LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            "<if test='semester != null and semester != \"\"'> AND co.semester = #{semester}</if>" +
            "<if test='classId != null'> AND co.class_id = #{classId}</if>" +
            " ORDER BY co.id ASC" +
            "</script>")
    IPage<Map<String, Object>> selectCoursePage(IPage<Map<String, Object>> page,
                                                @Param("keyword") String keyword,
                                                @Param("semester") String semester,
                                                @Param("classId") Long classId);

    /** 课程下拉列表 */
    @Select("SELECT id, course_name AS courseName, course_code AS courseCode FROM t_course WHERE del_flag = 0 ORDER BY id ASC")
    List<Map<String, Object>> selectCourseOptions();
}