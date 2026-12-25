package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hnau.campus.entity.DormBed;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 宿舍床位 Mapper
 */
@Mapper
public interface DormBedMapper extends BaseMapper<DormBed> {

    /**
     * H5 浏览用：房间下床位（不返回占用学生信息）
     */
    @Select("""
            SELECT id, room_id AS roomId, bed_no AS bedNo, status, remark
            FROM t_dorm_bed
            WHERE del_flag = 0 AND room_id = #{roomId}
            ORDER BY LENGTH(bed_no), bed_no ASC
            """)
    List<Map<String, Object>> selectByRoom(@Param("roomId") Long roomId);

    /**
     * 管理端：房间下床位 + 当前占用人
     */
    @Select("""
            SELECT bd.id, bd.room_id AS roomId, bd.bed_no AS bedNo, bd.status, bd.remark,
                   a.id AS assignmentId, u.real_name AS occupantName, u.student_no AS occupantNo
            FROM t_dorm_bed bd
            LEFT JOIN t_dorm_assignment a ON a.bed_id = bd.id AND a.status = 0 AND a.del_flag = 0
            LEFT JOIN sys_user u ON u.id = a.student_id
            WHERE bd.del_flag = 0 AND bd.room_id = #{roomId}
            ORDER BY LENGTH(bd.bed_no), bd.bed_no ASC
            """)
    List<Map<String, Object>> selectAdminListByRoom(@Param("roomId") Long roomId);

    /**
     * 选房扣床位：条件更新防超卖，影响 0 行说明已被占用或已停用
     */
    @Update("""
            UPDATE t_dorm_bed SET status = 1, update_by = #{operatorId}, update_time = NOW()
            WHERE id = #{id} AND status = 0 AND del_flag = 0
            """)
    int markAssigned(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /**
     * 释放床位：仅已分配床位可置回空闲
     */
    @Update("""
            UPDATE t_dorm_bed SET status = 0, update_by = #{operatorId}, update_time = NOW()
            WHERE id = #{id} AND status = 1 AND del_flag = 0
            """)
    int markFree(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /**
     * 管理端导出：床位资源 + 当前有效分配结果
     */
    @Select("""
            <script>
            SELECT b.building_name AS buildingName, b.gender, r.floor_no AS floorNo, r.room_no AS roomNo,
                   bd.bed_no AS bedNo, bd.status AS bedStatus,
                   u.student_no AS studentNo, u.real_name AS realName, c.class_name AS className,
                   DATE_FORMAT(a.assigned_time, '%Y-%m-%d %H:%i:%s') AS assignedTime,
                   s.session_name AS sessionName
            FROM t_dorm_bed bd
            JOIN t_dorm_room r ON r.id = bd.room_id AND r.del_flag = 0
            JOIN t_dorm_building b ON b.id = r.building_id AND b.del_flag = 0
            LEFT JOIN t_dorm_assignment a ON a.bed_id = bd.id AND a.status = 0 AND a.del_flag = 0
            LEFT JOIN sys_user u ON u.id = a.student_id
            LEFT JOIN t_class c ON c.id = u.class_id
            LEFT JOIN t_dorm_session s ON s.id = a.session_id
            WHERE bd.del_flag = 0
            <if test="buildingId != null"> AND b.id = #{buildingId}</if>
            <if test="status != null"> AND bd.status = #{status}</if>
            ORDER BY b.id ASC, r.floor_no ASC, r.room_no ASC, LENGTH(bd.bed_no), bd.bed_no ASC
            </script>
            """)
    List<Map<String, Object>> selectExportRows(@Param("buildingId") Long buildingId,
                                               @Param("status") Integer status);
}
