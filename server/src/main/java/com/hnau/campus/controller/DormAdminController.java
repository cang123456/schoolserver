package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.config.DormProperties;
import com.hnau.campus.dto.DormBedStatusDTO;
import com.hnau.campus.dto.DormReleaseDTO;
import com.hnau.campus.dto.DormSessionStatusDTO;
import com.hnau.campus.entity.DormBed;
import com.hnau.campus.entity.DormBuilding;
import com.hnau.campus.entity.DormRoom;
import com.hnau.campus.entity.DormSession;
import com.hnau.campus.service.DormAdminService;
import com.hnau.campus.service.DormExcelService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 宿舍管理端接口：概览、楼栋/房间/床位/时段维护、分配查询与释放、导入导出
 */
@RestController
@RequestMapping("/admin/dorm")
@RequiredArgsConstructor
public class DormAdminController {

    private final DormProperties dormProperties;

    private final DormAdminService adminService;

    private final DormExcelService excelService;

    // ------------------------------------------------------------------
    // 概览
    // ------------------------------------------------------------------

    /** 选房概览 */
    @GetMapping("/overview")
    @RequiresPerm("dorm:overview:view")
    public R<Map<String, Object>> overview() {
        ensureEnabled();
        return R.ok(adminService.overview());
    }

    // ------------------------------------------------------------------
    // 楼栋
    // ------------------------------------------------------------------

    /** 楼栋列表 */
    @GetMapping("/buildings")
    @RequiresPerm("dorm:resource:list")
    public R<List<Map<String, Object>>> listBuildings() {
        ensureEnabled();
        return R.ok(adminService.listBuildings());
    }

    /** 新增楼栋 */
    @PostMapping("/buildings")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.INSERT)
    public R<Void> saveBuilding(@RequestBody DormBuilding building) {
        ensureEnabled();
        adminService.saveBuilding(building);
        return R.ok();
    }

    /** 修改楼栋 */
    @PutMapping("/buildings/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateBuilding(@PathVariable Long id, @RequestBody DormBuilding building) {
        ensureEnabled();
        adminService.updateBuilding(id, building);
        return R.ok();
    }

    /** 删除楼栋 */
    @DeleteMapping("/buildings/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.DELETE)
    public R<Void> deleteBuilding(@PathVariable Long id) {
        ensureEnabled();
        adminService.deleteBuilding(id);
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 房间
    // ------------------------------------------------------------------

    /** 房间列表（可按楼栋过滤） */
    @GetMapping("/rooms")
    @RequiresPerm("dorm:resource:list")
    public R<List<Map<String, Object>>> listRooms(@RequestParam(required = false) Long buildingId) {
        ensureEnabled();
        return R.ok(adminService.listRooms(buildingId));
    }

    /** 新增房间 */
    @PostMapping("/rooms")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.INSERT)
    public R<Void> saveRoom(@RequestBody DormRoom room) {
        ensureEnabled();
        adminService.saveRoom(room);
        return R.ok();
    }

    /** 修改房间 */
    @PutMapping("/rooms/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateRoom(@PathVariable Long id, @RequestBody DormRoom room) {
        ensureEnabled();
        adminService.updateRoom(id, room);
        return R.ok();
    }

    /** 删除房间 */
    @DeleteMapping("/rooms/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.DELETE)
    public R<Void> deleteRoom(@PathVariable Long id) {
        ensureEnabled();
        adminService.deleteRoom(id);
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 床位
    // ------------------------------------------------------------------

    /** 房间下床位列表 */
    @GetMapping("/beds")
    @RequiresPerm("dorm:resource:list")
    public R<List<Map<String, Object>>> listBeds(@RequestParam Long roomId) {
        ensureEnabled();
        return R.ok(adminService.listBeds(roomId));
    }

    /** 新增床位 */
    @PostMapping("/beds")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.INSERT)
    public R<Void> saveBed(@RequestBody DormBed bed) {
        ensureEnabled();
        adminService.saveBed(bed);
        return R.ok();
    }

    /** 修改床位 */
    @PutMapping("/beds/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateBed(@PathVariable Long id, @RequestBody DormBed bed) {
        ensureEnabled();
        adminService.updateBed(id, bed);
        return R.ok();
    }

    /** 删除床位 */
    @DeleteMapping("/beds/{id}")
    @RequiresPerm("dorm:resource:list")
    @OperLog(title = "宿舍管理", type = BusinessType.DELETE)
    public R<Void> deleteBed(@PathVariable Long id) {
        ensureEnabled();
        adminService.deleteBed(id);
        return R.ok();
    }

    /** 床位停用/启用 */
    @PutMapping("/beds/{id}/status")
    @RequiresPerm("dorm:bed:disable")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateBedStatus(@PathVariable Long id, @RequestBody(required = false) DormBedStatusDTO dto) {
        ensureEnabled();
        adminService.updateBedStatus(id, dto == null ? null : dto.getStatus());
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 开放时段
    // ------------------------------------------------------------------

    /** 批次列表 */
    @GetMapping("/sessions")
    @RequiresPerm("dorm:session:list")
    public R<List<Map<String, Object>>> listSessions() {
        ensureEnabled();
        return R.ok(adminService.listSessions());
    }

    /** 新增批次 */
    @PostMapping("/sessions")
    @RequiresPerm("dorm:session:list")
    @OperLog(title = "宿舍管理", type = BusinessType.INSERT)
    public R<Void> saveSession(@RequestBody DormSession session) {
        ensureEnabled();
        adminService.saveSession(session);
        return R.ok();
    }

    /** 修改批次 */
    @PutMapping("/sessions/{id}")
    @RequiresPerm("dorm:session:list")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateSession(@PathVariable Long id, @RequestBody DormSession session) {
        ensureEnabled();
        adminService.updateSession(id, session);
        return R.ok();
    }

    /** 删除批次 */
    @DeleteMapping("/sessions/{id}")
    @RequiresPerm("dorm:session:list")
    @OperLog(title = "宿舍管理", type = BusinessType.DELETE)
    public R<Void> deleteSession(@PathVariable Long id) {
        ensureEnabled();
        adminService.deleteSession(id);
        return R.ok();
    }

    /** 启用/停用批次 */
    @PutMapping("/sessions/{id}/status")
    @RequiresPerm("dorm:session:enable")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> updateSessionEnabled(@PathVariable Long id, @RequestBody(required = false) DormSessionStatusDTO dto) {
        ensureEnabled();
        adminService.updateSessionEnabled(id, dto == null ? null : dto.getEnabled());
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 分配记录
    // ------------------------------------------------------------------

    /** 分配记录分页 */
    @GetMapping("/assignments")
    @RequiresPerm("dorm:assignment:list")
    public R<IPage<Map<String, Object>>> pageAssignments(@RequestParam(required = false) Integer page,
                                                         @RequestParam(required = false) Integer size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) Long buildingId,
                                                         @RequestParam(required = false) Integer status) {
        ensureEnabled();
        return R.ok(adminService.pageAssignments(page, size, keyword, buildingId, status));
    }

    /** 释放分配 */
    @PostMapping("/assignments/{id}/release")
    @RequiresPerm("dorm:assignment:release")
    @OperLog(title = "宿舍管理", type = BusinessType.UPDATE)
    public R<Void> releaseAssignment(@PathVariable Long id, @RequestBody(required = false) DormReleaseDTO dto) {
        ensureEnabled();
        adminService.releaseAssignment(id, dto == null ? null : dto.getReason());
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 导入导出
    // ------------------------------------------------------------------

    /** 下载导入模板 */
    @GetMapping("/import/template")
    @RequiresPerm("dorm:import")
    public void importTemplate(HttpServletResponse response) throws IOException {
        ensureEnabled();
        excelService.writeTemplate(response);
    }

    /** 批量导入资源 */
    @PostMapping("/import")
    @RequiresPerm("dorm:import")
    @OperLog(title = "宿舍管理", type = BusinessType.IMPORT)
    public R<Map<String, Object>> importBeds(@RequestParam("file") MultipartFile file) throws IOException {
        ensureEnabled();
        return R.ok(excelService.importBeds(file));
    }

    /** 导出资源与分配结果 */
    @GetMapping("/export")
    @RequiresPerm("dorm:export")
    @OperLog(title = "宿舍管理", type = BusinessType.EXPORT)
    public void export(@RequestParam(required = false) Long buildingId,
                       @RequestParam(required = false) Integer status,
                       HttpServletResponse response) throws IOException {
        ensureEnabled();
        excelService.export(response, buildingId, status);
    }

    private void ensureEnabled() {
        if (!dormProperties.isEnabled()) {
            throw new BizException(50300, "宿舍功能暂未开放");
        }
    }
}
