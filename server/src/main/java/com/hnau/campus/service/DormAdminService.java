package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.DormAssignment;
import com.hnau.campus.entity.DormBed;
import com.hnau.campus.entity.DormBuilding;
import com.hnau.campus.entity.DormRoom;
import com.hnau.campus.entity.DormSession;
import com.hnau.campus.mapper.DormAssignmentMapper;
import com.hnau.campus.mapper.DormBedMapper;
import com.hnau.campus.mapper.DormBuildingMapper;
import com.hnau.campus.mapper.DormRoomMapper;
import com.hnau.campus.mapper.DormSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 宿舍管理端服务：概览、楼栋/房间/床位/时段维护、分配查询与释放
 */
@Service
@RequiredArgsConstructor
public class DormAdminService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DormBuildingMapper buildingMapper;

    private final DormRoomMapper roomMapper;

    private final DormBedMapper bedMapper;

    private final DormSessionMapper sessionMapper;

    private final DormAssignmentMapper assignmentMapper;

    private final DormSessionService sessionService;

    // ------------------------------------------------------------------
    // 概览
    // ------------------------------------------------------------------

    /**
     * 选房概览：资源/分配统计 + 当前生效批次
     */
    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>(assignmentMapper.selectOverview());
        data.put("session", sessionService.activeView());
        return data;
    }

    // ------------------------------------------------------------------
    // 楼栋
    // ------------------------------------------------------------------

    public List<Map<String, Object>> listBuildings() {
        return buildingMapper.selectAdminList();
    }

    public void saveBuilding(DormBuilding req) {
        DormBuilding building = new DormBuilding();
        applyBuilding(building, req);
        if (req.getStatus() == null) {
            building.setStatus(1);
        }
        ensureBuildingNameUnique(building.getBuildingName(), null);
        try {
            buildingMapper.insert(building);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "楼栋名称已存在");
        }
    }

    public void updateBuilding(Long id, DormBuilding req) {
        DormBuilding existing = buildingMapper.selectById(id);
        if (existing == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        DormBuilding building = new DormBuilding();
        applyBuilding(building, req);
        building.setStatus(req.getStatus() == null ? existing.getStatus() : req.getStatus());
        ensureBuildingNameUnique(building.getBuildingName(), id);
        existing.setBuildingName(building.getBuildingName());
        existing.setGender(building.getGender());
        existing.setArea(building.getArea());
        existing.setFloors(building.getFloors());
        existing.setRemark(building.getRemark());
        existing.setStatus(building.getStatus());
        try {
            buildingMapper.updateById(existing);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "楼栋名称已存在");
        }
    }

    public void deleteBuilding(Long id) {
        DormBuilding building = buildingMapper.selectById(id);
        if (building == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        Long roomCount = roomMapper.selectCount(new LambdaQueryWrapper<DormRoom>().eq(DormRoom::getBuildingId, id));
        if (roomCount != null && roomCount > 0) {
            throw new BizException(40906, "楼栋下存在房间，不能删除");
        }
        Long assignCount = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getBuildingId, id));
        if (assignCount != null && assignCount > 0) {
            throw new BizException(40906, "楼栋存在分配记录，不能删除");
        }
        buildingMapper.deleteById(id);
    }

    private void applyBuilding(DormBuilding target, DormBuilding req) {
        String name = trimToNull(req.getBuildingName());
        if (name == null) {
            throw new BizException(40001, "楼栋名称不能为空");
        }
        if (name.length() > 50) {
            throw new BizException(40001, "楼栋名称不能超过50个字符");
        }
        String gender = DormQueryService.normalizeBuildingGender(req.getGender());
        if (gender == null) {
            throw new BizException(40001, "楼栋性别只能为男/女/混");
        }
        String area = trimToNull(req.getArea());
        if (area != null && area.length() > 50) {
            throw new BizException(40001, "区域不能超过50个字符");
        }
        if (req.getFloors() != null && (req.getFloors() < 1 || req.getFloors() > 99)) {
            throw new BizException(40001, "楼层数需在1~99之间");
        }
        String remark = trimToNull(req.getRemark());
        if (remark != null && remark.length() > 200) {
            throw new BizException(40001, "备注不能超过200个字符");
        }
        if (req.getStatus() != null && req.getStatus() != 0 && req.getStatus() != 1) {
            throw new BizException(40001, "楼栋状态不合法");
        }
        target.setBuildingName(name);
        target.setGender(gender);
        target.setArea(area);
        target.setFloors(req.getFloors());
        target.setRemark(remark);
        target.setStatus(req.getStatus());
    }

    private void ensureBuildingNameUnique(String name, Long excludeId) {
        LambdaQueryWrapper<DormBuilding> wrapper = new LambdaQueryWrapper<DormBuilding>()
                .eq(DormBuilding::getBuildingName, name)
                .ne(excludeId != null, DormBuilding::getId, excludeId);
        Long count = buildingMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException(40001, "楼栋名称已存在");
        }
    }

    // ------------------------------------------------------------------
    // 房间
    // ------------------------------------------------------------------

    public List<Map<String, Object>> listRooms(Long buildingId) {
        return roomMapper.selectAdminList(buildingId);
    }

    public void saveRoom(DormRoom req) {
        if (req.getBuildingId() == null) {
            throw new BizException(40001, "请选择所属楼栋");
        }
        DormBuilding building = buildingMapper.selectById(req.getBuildingId());
        if (building == null) {
            throw new BizException(40400, "楼栋不存在");
        }
        DormRoom room = new DormRoom();
        applyRoom(room, req);
        room.setBuildingId(req.getBuildingId());
        ensureRoomNoUnique(req.getBuildingId(), room.getRoomNo(), null);
        try {
            roomMapper.insert(room);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "该楼栋下房间号已存在");
        }
    }

    public void updateRoom(Long id, DormRoom req) {
        DormRoom existing = roomMapper.selectById(id);
        if (existing == null) {
            throw new BizException(40400, "房间不存在");
        }
        DormRoom room = new DormRoom();
        applyRoom(room, req);
        ensureRoomNoUnique(existing.getBuildingId(), room.getRoomNo(), id);
        existing.setFloorNo(room.getFloorNo());
        existing.setRoomNo(room.getRoomNo());
        existing.setRoomType(room.getRoomType());
        if (req.getStatus() != null) {
            existing.setStatus(room.getStatus());
        }
        try {
            roomMapper.updateById(existing);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "该楼栋下房间号已存在");
        }
    }

    public void deleteRoom(Long id) {
        DormRoom room = roomMapper.selectById(id);
        if (room == null) {
            throw new BizException(40400, "房间不存在");
        }
        Long bedCount = bedMapper.selectCount(new LambdaQueryWrapper<DormBed>().eq(DormBed::getRoomId, id));
        if (bedCount != null && bedCount > 0) {
            throw new BizException(40906, "房间下存在床位，不能删除");
        }
        Long assignCount = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getRoomId, id));
        if (assignCount != null && assignCount > 0) {
            throw new BizException(40906, "房间存在分配记录，不能删除");
        }
        roomMapper.deleteById(id);
    }

    private void applyRoom(DormRoom target, DormRoom req) {
        if (req.getFloorNo() == null || req.getFloorNo() < 1 || req.getFloorNo() > 99) {
            throw new BizException(40001, "楼层需在1~99之间");
        }
        String roomNo = trimToNull(req.getRoomNo());
        if (roomNo == null) {
            throw new BizException(40001, "房间号不能为空");
        }
        if (roomNo.length() > 20) {
            throw new BizException(40001, "房间号不能超过20个字符");
        }
        String roomType = trimToNull(req.getRoomType());
        if (roomType == null) {
            roomType = "STANDARD";
        }
        if (roomType.length() > 20) {
            throw new BizException(40001, "房型不能超过20个字符");
        }
        Integer status = req.getStatus();
        if (status == null) {
            status = 1;
        }
        if (status != 0 && status != 1) {
            throw new BizException(40001, "房间状态不合法");
        }
        target.setFloorNo(req.getFloorNo());
        target.setRoomNo(roomNo);
        target.setRoomType(roomType);
        target.setStatus(status);
    }

    private void ensureRoomNoUnique(Long buildingId, String roomNo, Long excludeId) {
        LambdaQueryWrapper<DormRoom> wrapper = new LambdaQueryWrapper<DormRoom>()
                .eq(DormRoom::getBuildingId, buildingId)
                .eq(DormRoom::getRoomNo, roomNo)
                .ne(excludeId != null, DormRoom::getId, excludeId);
        Long count = roomMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException(40001, "该楼栋下房间号已存在");
        }
    }

    // ------------------------------------------------------------------
    // 床位
    // ------------------------------------------------------------------

    public List<Map<String, Object>> listBeds(Long roomId) {
        if (roomId == null) {
            throw new BizException(40001, "请选择房间");
        }
        DormRoom room = roomMapper.selectById(roomId);
        if (room == null) {
            throw new BizException(40400, "房间不存在");
        }
        return bedMapper.selectAdminListByRoom(roomId);
    }

    public void saveBed(DormBed req) {
        if (req.getRoomId() == null) {
            throw new BizException(40001, "请选择所属房间");
        }
        DormRoom room = roomMapper.selectById(req.getRoomId());
        if (room == null) {
            throw new BizException(40400, "房间不存在");
        }
        String bedNo = trimToNull(req.getBedNo());
        if (bedNo == null) {
            throw new BizException(40001, "床位编号不能为空");
        }
        if (bedNo.length() > 20) {
            throw new BizException(40001, "床位编号不能超过20个字符");
        }
        String remark = trimToNull(req.getRemark());
        if (remark != null && remark.length() > 100) {
            throw new BizException(40001, "备注不能超过100个字符");
        }
        Long dup = bedMapper.selectCount(new LambdaQueryWrapper<DormBed>()
                .eq(DormBed::getRoomId, req.getRoomId())
                .eq(DormBed::getBedNo, bedNo));
        if (dup != null && dup > 0) {
            throw new BizException(40001, "该房间下床位编号已存在");
        }
        DormBed bed = new DormBed();
        bed.setRoomId(req.getRoomId());
        bed.setBedNo(bedNo);
        bed.setRemark(remark);
        bed.setStatus(0);
        try {
            bedMapper.insert(bed);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "该房间下床位编号已存在");
        }
    }

    public void updateBed(Long id, DormBed req) {
        DormBed existing = bedMapper.selectById(id);
        if (existing == null) {
            throw new BizException(40400, "床位不存在");
        }
        String bedNo = trimToNull(req.getBedNo());
        if (bedNo == null) {
            throw new BizException(40001, "床位编号不能为空");
        }
        if (bedNo.length() > 20) {
            throw new BizException(40001, "床位编号不能超过20个字符");
        }
        String remark = trimToNull(req.getRemark());
        if (remark != null && remark.length() > 100) {
            throw new BizException(40001, "备注不能超过100个字符");
        }
        Long dup = bedMapper.selectCount(new LambdaQueryWrapper<DormBed>()
                .eq(DormBed::getRoomId, existing.getRoomId())
                .eq(DormBed::getBedNo, bedNo)
                .ne(DormBed::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException(40001, "该房间下床位编号已存在");
        }
        existing.setBedNo(bedNo);
        existing.setRemark(remark);
        try {
            bedMapper.updateById(existing);
        } catch (DuplicateKeyException e) {
            throw new BizException(40001, "该房间下床位编号已存在");
        }
    }

    public void deleteBed(Long id) {
        DormBed bed = bedMapper.selectById(id);
        if (bed == null) {
            throw new BizException(40400, "床位不存在");
        }
        if (bed.getStatus() != null && bed.getStatus() == 1) {
            throw new BizException(40906, "床位已分配，不能删除");
        }
        Long assignCount = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getBedId, id));
        if (assignCount != null && assignCount > 0) {
            throw new BizException(40906, "床位存在分配记录，不能删除");
        }
        bedMapper.deleteById(id);
    }

    /**
     * 床位停用/启用：已分配床位必须先释放才能停用，已分配床位也不能直接置为空闲
     */
    public void updateBedStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 2)) {
            throw new BizException(40001, "床位状态只能设置为0空闲或2停用");
        }
        DormBed bed = bedMapper.selectById(id);
        if (bed == null) {
            throw new BizException(40400, "床位不存在");
        }
        int current = bed.getStatus() == null ? 0 : bed.getStatus();
        if (status == 2) {
            if (current == 1) {
                throw new BizException(40906, "该床位已分配，请先释放分配后再停用");
            }
            if (current == 2) {
                return;
            }
            if (assignmentMapper.selectActiveByBed(id) != null) {
                throw new BizException(40906, "该床位存在有效分配，请先释放后再停用");
            }
        } else {
            if (current == 0) {
                return;
            }
            if (current == 1) {
                throw new BizException(40906, "该床位已分配，不能直接启用为空闲");
            }
        }
        DormBed patch = new DormBed();
        patch.setId(id);
        patch.setStatus(status);
        bedMapper.updateById(patch);
    }

    // ------------------------------------------------------------------
    // 开放时段
    // ------------------------------------------------------------------

    public List<Map<String, Object>> listSessions() {
        LocalDateTime now = LocalDateTime.now();
        List<DormSession> sessions = sessionMapper.selectList(
                new LambdaQueryWrapper<DormSession>().orderByDesc(DormSession::getStartTime)
                        .orderByDesc(DormSession::getId));
        List<Map<String, Object>> result = new ArrayList<>(sessions.size());
        for (DormSession s : sessions) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", s.getId());
            row.put("sessionName", s.getSessionName());
            row.put("startTime", s.getStartTime() == null ? null : s.getStartTime().format(FMT));
            row.put("endTime", s.getEndTime() == null ? null : s.getEndTime().format(FMT));
            row.put("enabled", s.getEnabled());
            row.put("status", sessionService.statusOf(s, now));
            row.put("remark", s.getRemark());
            row.put("createTime", s.getCreateTime() == null ? null : s.getCreateTime().format(FMT));
            result.add(row);
        }
        return result;
    }

    public void saveSession(DormSession req) {
        DormSession session = new DormSession();
        applySession(session, req);
        if (session.getEnabled() == 1) {
            checkSessionOverlap(session, null);
        }
        sessionMapper.insert(session);
    }

    public void updateSession(Long id, DormSession req) {
        DormSession existing = sessionMapper.selectById(id);
        if (existing == null) {
            throw new BizException(40400, "选房批次不存在");
        }
        DormSession session = new DormSession();
        applySession(session, req);
        session.setEnabled(req.getEnabled() == null ? existing.getEnabled() : session.getEnabled());
        if (session.getEnabled() == 1) {
            checkSessionOverlap(session, id);
        }
        existing.setSessionName(session.getSessionName());
        existing.setStartTime(session.getStartTime());
        existing.setEndTime(session.getEndTime());
        existing.setEnabled(session.getEnabled());
        existing.setRemark(session.getRemark());
        sessionMapper.updateById(existing);
    }

    public void deleteSession(Long id) {
        DormSession session = sessionMapper.selectById(id);
        if (session == null) {
            throw new BizException(40400, "选房批次不存在");
        }
        Long assignCount = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getSessionId, id));
        if (assignCount != null && assignCount > 0) {
            throw new BizException(40906, "该批次存在分配记录，不能删除");
        }
        sessionMapper.deleteById(id);
    }

    /**
     * 启用/停用批次：启用时校验与其它已启用批次时间不重叠
     */
    public void updateSessionEnabled(Long id, Integer enabled) {
        if (enabled == null || (enabled != 0 && enabled != 1)) {
            throw new BizException(40001, "启用状态只能是0或1");
        }
        DormSession existing = sessionMapper.selectById(id);
        if (existing == null) {
            throw new BizException(40400, "选房批次不存在");
        }
        if (enabled == 1) {
            checkSessionOverlap(existing, id);
        }
        DormSession patch = new DormSession();
        patch.setId(id);
        patch.setEnabled(enabled);
        sessionMapper.updateById(patch);
    }

    private void applySession(DormSession target, DormSession req) {
        String name = trimToNull(req.getSessionName());
        if (name == null) {
            throw new BizException(40001, "批次名称不能为空");
        }
        if (name.length() > 50) {
            throw new BizException(40001, "批次名称不能超过50个字符");
        }
        if (req.getStartTime() == null || req.getEndTime() == null) {
            throw new BizException(40001, "开始时间和结束时间不能为空");
        }
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BizException(40001, "结束时间必须晚于开始时间");
        }
        Integer enabled = req.getEnabled();
        if (enabled == null) {
            enabled = 0;
        }
        if (enabled != 0 && enabled != 1) {
            throw new BizException(40001, "启用状态只能是0或1");
        }
        String remark = trimToNull(req.getRemark());
        if (remark != null && remark.length() > 200) {
            throw new BizException(40001, "备注不能超过200个字符");
        }
        target.setSessionName(name);
        target.setStartTime(req.getStartTime());
        target.setEndTime(req.getEndTime());
        target.setEnabled(enabled);
        target.setRemark(remark);
    }

    private void checkSessionOverlap(DormSession session, Long excludeId) {
        LambdaQueryWrapper<DormSession> wrapper = new LambdaQueryWrapper<DormSession>()
                .eq(DormSession::getEnabled, 1)
                .lt(DormSession::getStartTime, session.getEndTime())
                .gt(DormSession::getEndTime, session.getStartTime())
                .ne(excludeId != null, DormSession::getId, excludeId);
        List<DormSession> conflicts = sessionMapper.selectList(wrapper);
        if (!conflicts.isEmpty()) {
            throw new BizException(40001, "与已启用批次【" + conflicts.get(0).getSessionName() + "】时间重叠");
        }
    }

    // ------------------------------------------------------------------
    // 分配记录
    // ------------------------------------------------------------------

    public IPage<Map<String, Object>> pageAssignments(Integer page, Integer size, String keyword,
                                                      Long buildingId, Integer status) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        if (status != null && status != 0 && status != 1 && status != 2) {
            throw new BizException(40001, "分配状态不合法");
        }
        return assignmentMapper.selectAssignmentPage(new Page<>(pageNo, pageSize), trimToNull(keyword), buildingId, status);
    }

    /**
     * 释放分配：需填写原因；分配置为已释放并回收床位，事务内完成
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseAssignment(Long id, String reason) {
        String trimmedReason = trimToNull(reason);
        if (trimmedReason == null) {
            throw new BizException(40001, "请填写释放原因");
        }
        if (trimmedReason.length() > 200) {
            throw new BizException(40001, "释放原因不能超过200个字符");
        }
        DormAssignment assignment = assignmentMapper.selectById(id);
        if (assignment == null) {
            throw new BizException(40400, "分配记录不存在");
        }
        if (assignment.getStatus() == null || assignment.getStatus() != 0) {
            throw new BizException(40001, "该分配已释放或已作废，请刷新后重试");
        }
        LoginUser operator = UserContext.get();
        Long operatorId = operator == null ? null : operator.id();
        int rows = assignmentMapper.release(id, trimmedReason, operatorId);
        if (rows != 1) {
            throw new BizException(40001, "分配状态已变化，请刷新后重试");
        }
        DormBed bed = bedMapper.selectById(assignment.getBedId());
        if (bed != null) {
            int bedStatus = bed.getStatus() == null ? 0 : bed.getStatus();
            if (bedStatus == 2) {
                throw new BizException(40906, "床位已停用，无法释放分配，请先启用床位");
            }
            if (bedStatus == 1) {
                int freed = bedMapper.markFree(bed.getId(), operatorId);
                if (freed != 1) {
                    throw new BizException(500, "床位状态异常，请刷新后重试");
                }
            }
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
