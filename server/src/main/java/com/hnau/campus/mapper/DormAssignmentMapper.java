package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hnau.campus.entity.DormAssignment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Map;

/**
 * 宿舍分配记录 Mapper
 */
@Mapper
public interface DormAssignmentMapper extends BaseMapper<DormAssignment> {

    String COLUMNS = "id, session_id, student_id, building_id, room_id, bed_id, status, assigned_time, "
            + "release_time, release_reason, release_by, create_by, create_time, update_by, update_time, del_flag";

    /** 查询学生当前有效分配 */
    @Select("SELECT " + COLUMNS + " FROM t_dorm_assignment "
            + "WHERE student_id = #{studentId} AND status = 0 AND del_flag = 0 LIMIT 1")
    DormAssignment selectActiveByStudent(@Param("studentId") Long studentId);

    /** 查询床位当前有效分配 */
    @Select("SELECT " + COLUMNS + " FROM t_dorm_assignment "
            + "WHERE bed_id = #{bedId} AND status = 0 AND del_flag = 0 LIMIT 1")
    DormAssignment selectActiveByBed(@Param("bedId") Long bedId);

    /** 分配详情（选房成功 / 幂等返回使用） */
    @Select("""
            SELECT a.id AS assignmentId,
                   DATE_FORMAT(a.assigned_time, '%Y-%m-%d %H:%i:%s') AS assignedTime,
                   b.building_name AS buildingName, r.floor_no AS floorNo, r.room_no AS roomNo,
                   bd.bed_no AS bedNo, s.session_name AS sessionName
            FROM t_dorm_assignment a
            LEFT JOIN t_dorm_building b ON b.id = a.building_id
            LEFT JOIN t_dorm_room r ON r.id = a.room_id
            LEFT JOIN t_dorm_bed bd ON bd.id = a.bed_id
            LEFT JOIN t_dorm_session s ON s.id = a.session_id
            WHERE a.id = #{id} AND a.del_flag = 0
            """)
    Map<String, Object> selectDetailById(@Param("id") Long id);

    /** 我的宿舍（当前有效分配） */
    @Select("""
            SELECT a.id AS assignmentId,
                   DATE_FORMAT(a.assigned_time, '%Y-%m-%d %H:%i:%s') AS assignedTime,
                   b.building_name AS buildingName, r.floor_no AS floorNo, r.room_no AS roomNo,
                   bd.bed_no AS bedNo, s.session_name AS sessionName
            FROM t_dorm_assignment a
            JOIN t_dorm_building b ON b.id = a.building_id
            JOIN t_dorm_room r ON r.id = a.room_id
            JOIN t_dorm_bed bd ON bd.id = a.bed_id
            LEFT JOIN t_dorm_session s ON s.id = a.session_id
            WHERE a.student_id = #{studentId} AND a.status = 0 AND a.del_flag = 0
            LIMIT 1
            """)
    Map<String, Object> selectMine(@Param("studentId") Long studentId);

    /** 管理端分配分页查询 */
    @Select("""
            <script>
            SELECT a.id, a.student_id AS studentId, u.username, u.real_name AS realName,
                   u.student_no AS studentNo, c.class_name AS className,
                   a.building_id AS buildingId, b.building_name AS buildingName,
                   r.floor_no AS floorNo, r.room_no AS roomNo, bd.bed_no AS bedNo,
                   DATE_FORMAT(a.assigned_time, '%Y-%m-%d %H:%i:%s') AS assignedTime,
                   a.status,
                   CASE a.status WHEN 0 THEN '有效' WHEN 1 THEN '已释放' ELSE '已作废' END AS statusText,
                   DATE_FORMAT(a.release_time, '%Y-%m-%d %H:%i:%s') AS releaseTime,
                   a.release_reason AS releaseReason,
                   s.session_name AS sessionName
            FROM t_dorm_assignment a
            LEFT JOIN sys_user u ON u.id = a.student_id
            LEFT JOIN t_class c ON c.id = u.class_id
            LEFT JOIN t_dorm_building b ON b.id = a.building_id
            LEFT JOIN t_dorm_room r ON r.id = a.room_id
            LEFT JOIN t_dorm_bed bd ON bd.id = a.bed_id
            LEFT JOIN t_dorm_session s ON s.id = a.session_id
            WHERE a.del_flag = 0
            <if test="keyword != null and keyword != ''">
                AND (u.username LIKE CONCAT('%', #{keyword}, '%')
                     OR u.real_name LIKE CONCAT('%', #{keyword}, '%')
                     OR u.student_no LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="buildingId != null"> AND a.building_id = #{buildingId}</if>
            <if test="status != null"> AND a.status = #{status}</if>
            ORDER BY a.status ASC, a.assigned_time DESC, a.id DESC
            </script>
            """)
    IPage<Map<String, Object>> selectAssignmentPage(Page<Map<String, Object>> page,
                                                    @Param("keyword") String keyword,
                                                    @Param("buildingId") Long buildingId,
                                                    @Param("status") Integer status);

    /** 释放分配（条件更新，防止重复释放） */
    @Update("""
            UPDATE t_dorm_assignment
            SET status = 1, release_time = NOW(), release_reason = #{reason},
                release_by = #{operatorId}, update_by = #{operatorId}, update_time = NOW()
            WHERE id = #{id} AND status = 0 AND del_flag = 0
            """)
    int release(@Param("id") Long id, @Param("reason") String reason, @Param("operatorId") Long operatorId);

    /** 管理端概览统计（单条 SQL 聚合） */
    @Select("""
            SELECT
              (SELECT COUNT(*) FROM t_dorm_building WHERE del_flag = 0) AS buildingCount,
              (SELECT COUNT(*) FROM t_dorm_room r
                 JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
                WHERE r.del_flag = 0) AS roomCount,
              (SELECT COUNT(*) FROM t_dorm_bed bd
                 JOIN t_dorm_room r ON r.id = bd.room_id AND r.del_flag = 0
                 JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
                WHERE bd.del_flag = 0) AS bedCount,
              (SELECT COUNT(*) FROM t_dorm_bed bd
                 JOIN t_dorm_room r ON r.id = bd.room_id AND r.del_flag = 0
                 JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
                WHERE bd.del_flag = 0 AND bd.status = 0) AS freeBeds,
              (SELECT COUNT(*) FROM t_dorm_bed bd
                 JOIN t_dorm_room r ON r.id = bd.room_id AND r.del_flag = 0
                 JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
                WHERE bd.del_flag = 0 AND bd.status = 1) AS assignedBeds,
              (SELECT COUNT(*) FROM t_dorm_bed bd
                 JOIN t_dorm_room r ON r.id = bd.room_id AND r.del_flag = 0
                 JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
                WHERE bd.del_flag = 0 AND bd.status = 2) AS disabledBeds,
              (SELECT COUNT(*) FROM t_dorm_assignment WHERE status = 0 AND del_flag = 0) AS activeAssignments,
              (SELECT COUNT(DISTINCT student_id) FROM t_dorm_assignment
                WHERE status = 0 AND del_flag = 0) AS participatedStudents
            """)
    Map<String, Object> selectOverview();
}
