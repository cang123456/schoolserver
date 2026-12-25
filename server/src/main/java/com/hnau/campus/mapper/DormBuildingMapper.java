package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hnau.campus.entity.DormBuilding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 宿舍楼栋 Mapper
 */
@Mapper
public interface DormBuildingMapper extends BaseMapper<DormBuilding> {

    /**
     * H5 浏览用：启用楼栋列表 + 空闲/总床位数（停用床位不计入总床位数）
     */
    @Select("""
            SELECT b.id, b.building_name AS buildingName, b.gender, b.area, b.floors, b.remark, b.status,
                   COALESCE(SUM(CASE WHEN bd.status = 0 THEN 1 ELSE 0 END), 0) AS freeBeds,
                   COALESCE(SUM(CASE WHEN bd.id IS NOT NULL AND bd.status <> 2 THEN 1 ELSE 0 END), 0) AS totalBeds
            FROM t_dorm_building b
            LEFT JOIN t_dorm_room r ON r.building_id = b.id AND r.status = 1 AND r.del_flag = 0
            LEFT JOIN t_dorm_bed bd ON bd.room_id = r.id AND bd.del_flag = 0
            WHERE b.del_flag = 0 AND b.status = 1
            GROUP BY b.id
            ORDER BY b.id ASC
            """)
    List<Map<String, Object>> selectEnabledWithStats();

    /**
     * 管理端：全部楼栋（含停用）+ 房间/床位数量
     */
    @Select("""
            SELECT b.id, b.building_name AS buildingName, b.gender, b.area, b.floors, b.remark, b.status,
                   (SELECT COUNT(*) FROM t_dorm_room r
                     WHERE r.building_id = b.id AND r.del_flag = 0) AS roomCount,
                   (SELECT COUNT(*) FROM t_dorm_bed bd
                     JOIN t_dorm_room r2 ON r2.id = bd.room_id AND r2.del_flag = 0
                     WHERE r2.building_id = b.id AND bd.del_flag = 0) AS bedCount,
                   DATE_FORMAT(b.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM t_dorm_building b
            WHERE b.del_flag = 0
            ORDER BY b.id ASC
            """)
    List<Map<String, Object>> selectAdminList();
}
