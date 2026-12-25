package com.hnau.campus.service;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.entity.DormBed;
import com.hnau.campus.entity.DormBuilding;
import com.hnau.campus.entity.DormRoom;
import com.hnau.campus.entity.User;
import com.hnau.campus.mapper.DormBedMapper;
import com.hnau.campus.mapper.DormBuildingMapper;
import com.hnau.campus.mapper.DormRoomMapper;
import com.hnau.campus.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 宿舍浏览查询服务（H5 三级页面：楼栋 → 房间 → 床位）
 */
@Service
@RequiredArgsConstructor
public class DormQueryService {

    private final DormBuildingMapper buildingMapper;

    private final DormRoomMapper roomMapper;

    private final DormBedMapper bedMapper;

    private final UserMapper userMapper;

    /**
     * 楼栋列表：学生仅返回性别匹配的启用楼栋，教师/管理员可浏览全部启用楼栋
     */
    public List<Map<String, Object>> buildings(LoginUser user) {
        List<Map<String, Object>> list = buildingMapper.selectEnabledWithStats();
        if (user == null || !"student".equals(user.role())) {
            return list;
        }
        String studentGender = studentGenderCode(user.id());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : list) {
            if (genderAllowed(String.valueOf(row.get("gender")), studentGender)) {
                result.add(row);
            }
        }
        return result;
    }

    /**
     * 楼栋下启用房间列表
     */
    public List<Map<String, Object>> rooms(Long buildingId, LoginUser user) {
        if (buildingId == null) {
            throw new BizException(40001, "请选择楼栋");
        }
        DormBuilding building = buildingMapper.selectById(buildingId);
        if (building == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        if (building.getStatus() == null || building.getStatus() != 1) {
            throw new BizException(40905, "该楼栋已停用");
        }
        if (user != null && "student".equals(user.role())) {
            String studentGender = studentGenderCode(user.id());
            if (!genderAllowed(building.getGender(), studentGender)) {
                throw new BizException(40904, "该楼栋性别与您的资料不符，请选择匹配的楼栋");
            }
        }
        return roomMapper.selectEnabledWithStats(buildingId);
    }

    /**
     * 房间下床位列表（不返回占用人信息）
     */
    public List<Map<String, Object>> beds(Long roomId) {
        if (roomId == null) {
            throw new BizException(40001, "请选择房间");
        }
        DormRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            throw new BizException(40400, "房间不存在");
        }
        if (room.getStatus() == null || room.getStatus() != 1) {
            throw new BizException(40905, "该房间已停用");
        }
        DormBuilding building = buildingMapper.selectById(room.getBuildingId());
        if (building == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        if (building.getStatus() == null || building.getStatus() != 1) {
            throw new BizException(40905, "该楼栋已停用");
        }
        List<Map<String, Object>> rows = bedMapper.selectByRoom(roomId);
        for (Map<String, Object> row : rows) {
            int status = toInt(row.get("status"));
            row.put("status", status);
            row.put("available", status == 0);
        }
        return rows;
    }

    /**
     * 选房前服务端反查并校验床位：停用/性别不符/状态异常统一拦截，不信任前端传入的楼栋房间
     */
    public BedRef requireSelectableBed(Long bedId, LoginUser user) {
        DormBed bed = bedMapper.selectById(bedId);
        if (bed == null) {
            throw new BizException(40400, "床位不存在");
        }
        if (toInt(bed.getStatus()) == 2) {
            throw new BizException(40905, "该床位已停用");
        }
        if (toInt(bed.getStatus()) != 0) {
            throw new BizException(40903, "手慢了，该床位已被其他同学选走");
        }
        DormRoom room = roomMapper.selectById(bed.getRoomId());
        if (room == null) {
            throw new BizException(40400, "房间不存在");
        }
        if (toInt(room.getStatus()) != 1) {
            throw new BizException(40905, "该房间已停用");
        }
        DormBuilding building = buildingMapper.selectById(room.getBuildingId());
        if (building == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        if (toInt(building.getStatus()) != 1) {
            throw new BizException(40905, "该楼栋已停用");
        }
        String studentGender = studentGenderCode(user.id());
        if (studentGender == null) {
            throw new BizException(40904, "您的性别信息为空，请联系管理员完善后再选房");
        }
        if (!genderAllowed(building.getGender(), studentGender)) {
            String allowed = "F".equalsIgnoreCase(building.getGender()) ? "女生" : "男生";
            throw new BizException(40904, "该楼栋仅限" + allowed + "选择，请选择性别匹配的楼栋");
        }
        return new BedRef(bed.getId(), room.getId(), building.getId(), building.getBuildingName(),
                room.getRoomNo(), room.getFloorNo(), bed.getBedNo());
    }

    /**
     * 学生性别归一化为 M/F，兼容历史数据「男/女」与导入数据「M/F」
     */
    public String studentGenderCode(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        String raw = user.getGender();
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if ("男".equals(value) || "M".equalsIgnoreCase(value)) {
            return "M";
        }
        if ("女".equals(value) || "F".equalsIgnoreCase(value)) {
            return "F";
        }
        return null;
    }

    /**
     * 楼栋性别是否允许该学生性别
     */
    public static boolean genderAllowed(String buildingGender, String userGenderCode) {
        if (buildingGender == null || "MIX".equalsIgnoreCase(buildingGender)) {
            return true;
        }
        if (userGenderCode == null) {
            return false;
        }
        return buildingGender.equalsIgnoreCase(userGenderCode);
    }

    /**
     * 楼栋性别归一化：男/M → M，女/F → F，混/MIX → MIX，非法返回 null
     */
    public static String normalizeBuildingGender(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if ("男".equals(value) || "M".equalsIgnoreCase(value)) {
            return "M";
        }
        if ("女".equals(value) || "F".equalsIgnoreCase(value)) {
            return "F";
        }
        if ("混".equals(value) || "MIX".equalsIgnoreCase(value)) {
            return "MIX";
        }
        return null;
    }

    private static int toInt(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }

    /**
     * 选房目标床位引用（由服务端反查得到）
     */
    public record BedRef(Long bedId, Long roomId, Long buildingId, String buildingName,
                         String roomNo, Integer floorNo, String bedNo) {
    }
}
