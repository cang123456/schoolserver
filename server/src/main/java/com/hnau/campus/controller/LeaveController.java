package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.dto.ApproveDTO;
import com.hnau.campus.dto.LeaveCancelDTO;
import com.hnau.campus.entity.LeaveApply;
import com.hnau.campus.service.LeaveService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 请假管理接口
 */
@RestController
@RequestMapping("/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    /** 请假列表 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Long classId) {
        return R.ok(leaveService.pageLeaves(page, size, status, keyword, classId));
    }

    /** 学生提交请假 */
    @PostMapping
    public R<Void> submit(@RequestBody LeaveApply apply) {
        leaveService.submit(apply);
        return R.ok();
    }

    /** 审批请假 */
    @OperLog(title = "请假管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}/approve")
    public R<Void> approve(@PathVariable Long id, @RequestBody ApproveDTO dto) {
        leaveService.approve(id, dto);
        return R.ok();
    }

    /** 撤销请假（学生撤销本人申请，管理员可代为撤销） */
    @OperLog(title = "请假管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}/cancel")
    public R<Map<String, Object>> cancel(@PathVariable Long id,
                                         @RequestBody(required = false) LeaveCancelDTO dto) {
        int rolled = leaveService.cancel(id, dto == null ? null : dto.reason());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("attendanceRolledBack", rolled);
        return R.ok(data);
    }

    /** 我的请假记录 */
    @GetMapping("/my")
    public R<IPage<Map<String, Object>>> my(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String status) {
        return R.ok(leaveService.myLeaves(page, size, status));
    }

    /** 请假类型 */
    @GetMapping("/types")
    public R<List<Map<String, Object>>> types() {
        return R.ok(leaveService.leaveTypes());
    }
}