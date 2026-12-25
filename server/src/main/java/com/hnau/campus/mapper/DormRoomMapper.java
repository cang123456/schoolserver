package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hnau.campus.entity.DormRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 宿舍房间 Mapper
 */
@Mapper
public interface DormRoomMapper extends BaseMapper<DormRoom> {

    /**
     * H5 浏览用：楼栋下启用房间 + 空闲/总床位数
     */
    @Select("""
            SELECT r.id, r.building_id AS buildingId, r.floor_no AS floorNo, r.room_no AS roomNo,
                   r.room_type AS roomType,
                   COALESCE(SUM(CASE WHEN bd.status = 0 THEN 1 ELSE 0 END), 0) AS freeBeds,
                   COALESCE(SUM(CASE WHEN bd.id IS NOT NULL AND bd.status <> 2 THEN 1 ELSE 0 END), 0) AS totalBeds
            FROM t_dorm_room r
            LEFT JOIN t_dorm_bed bd ON bd.room_id = r.id AND bd.del_flag = 0
            WHERE r.del_flag = 0 AND r.status = 1 AND r.building_id = #{buildingId}
            GROUP BY r.id
            ORDER BY r.floor_no ASC, r.room_no ASC
            """)
    List<Map<String, Object>> selectEnabledWithStats(@Param("buildingId") Long buildingId);

    /**
     * 管理端：房间列表（可按楼栋筛选，含停用）
     */
    @Select("""
            <script>
            SELECT r.id, r.building_id AS buildingId, b.building_name AS buildingName,
                   r.floor_no AS floorNo, r.room_no AS roomNo, r.room_type AS roomType, r.status,
                   (SELECT COUNT(*) FROM t_dorm_bed bd
                     WHERE bd.room_id = r.id AND bd.del_flag = 0) AS bedCount,
                   DATE_FORMAT(r.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM t_dorm_room r
            LEFT JOIN t_dorm_building b ON b.id = r.building_id
            WHERE r.del_flag = 0
            <if test="buildingId != null"> AND r.building_id = #{buildingId}</if>
            ORDER BY r.building_id ASC, r.floor_no ASC, r.room_no ASC
            </script>
            """)
    List<Map<String, Object>> selectAdminList(@Param("buildingId") Long buildingId);
}
