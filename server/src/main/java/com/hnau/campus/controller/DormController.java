package com.hnau.campus.controller;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.R;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.config.DormProperties;
import com.hnau.campus.dto.DormSelectDTO;
import com.hnau.campus.service.DormQueryService;
import com.hnau.campus.service.DormSelectService;
import com.hnau.campus.service.DormSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 宿舍随心选 H5 接口：批次状态、楼栋/房间/床位浏览、提交选房、我的宿舍
 */
@RestController
@RequestMapping("/dorm")
@RequiredArgsConstructor
public class DormController {

    private final DormProperties dormProperties;

    private final DormSessionService sessionService;

    private final DormQueryService queryService;

    private final DormSelectService selectService;

    /** 当前/最近选房批次状态 */
    @GetMapping("/session/active")
    public R<Map<String, Object>> activeSession() {
        ensureEnabled();
        return R.ok(sessionService.activeView());
    }

    /** 启用楼栋列表（学生按性别过滤，含空闲/总床位统计） */
    @GetMapping("/buildings")
    public R<List<Map<String, Object>>> buildings() {
        ensureEnabled();
        return R.ok(queryService.buildings(UserContext.get()));
    }

    /** 楼栋下启用房间列表 */
    @GetMapping("/buildings/{id}/rooms")
    public R<List<Map<String, Object>>> rooms(@PathVariable Long id) {
        ensureEnabled();
        return R.ok(queryService.rooms(id, UserContext.get()));
    }

    /** 房间下床位列表（不返回占用人信息） */
    @GetMapping("/rooms/{id}/beds")
    public R<List<Map<String, Object>>> beds(@PathVariable Long id) {
        ensureEnabled();
        return R.ok(queryService.beds(id));
    }

    /** 提交选房（仅学生；同床幂等） */
    @PostMapping("/select")
    public R<Map<String, Object>> select(@RequestBody(required = false) DormSelectDTO dto) {
        ensureEnabled();
        return R.ok(selectService.select(dto == null ? null : dto.getBedId()));
    }

    /** 我的宿舍（当前有效分配） */
    @GetMapping("/mine")
    public R<Map<String, Object>> mine() {
        ensureEnabled();
        return R.ok(selectService.mine());
    }

    private void ensureEnabled() {
        if (!dormProperties.isEnabled()) {
            throw new BizException(50300, "宿舍功能暂未开放");
        }
    }
}
