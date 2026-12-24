package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.entity.ClassInfo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 班级数据访问
 */
public interface ClassInfoMapper extends BaseMapper<ClassInfo> {

    /** 班级分页（带出班主任姓名） */
    @Select("<script>" +
            "SELECT c.id, c.class_name AS className, c.college, c.major, c.grade_year AS gradeYear, " +
            "c.head_teacher_id AS headTeacherId, t.real_name AS headTeacherName, c.student_count AS studentCount, " +
            "DATE_FORMAT(c.create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
            "FROM t_class c LEFT JOIN sys_user t ON t.id = c.head_teacher_id " +
            "WHERE c.del_flag = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (c.class_name LIKE CONCAT('%', #{keyword}, '%') OR c.college LIKE CONCAT('%', #{keyword}, '%') " +
            "OR c.major LIKE CONCAT('%', #{keyword}, '%'))</if>" +
            " ORDER BY c.id ASC" +
            "</script>")
    IPage<Map<String, Object>> selectClassPage(IPage<Map<String, Object>> page, @Param("keyword") String keyword);
}