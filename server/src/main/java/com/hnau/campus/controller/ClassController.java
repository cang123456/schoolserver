package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.ClassInfo;
import com.hnau.campus.service.ClassInfoService;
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

import java.util.List;
import java.util.Map;

/**
 * 班级管理接口
 */
@RestController
@RequestMapping("/classes")
@RequiredArgsConstructor
public class ClassController {

    private final ClassInfoService classInfoService;

    /** 班级分页列表 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword) {
        return R.ok(classInfoService.pageClasses(page, size, keyword));
    }

    /** 班级下拉列表 */
    @GetMapping("/all")
    public R<List<Map<String, Object>>> all() {
        return R.ok(classInfoService.options());
    }

    /** 新增班级 */
    @OperLog(title = "班级管理", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody ClassInfo info) {
        classInfoService.saveClass(info);
        return R.ok();
    }

    /** 修改班级 */
    @OperLog(title = "班级管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody ClassInfo info) {
        classInfoService.updateClass(id, info);
        return R.ok();
    }

    /** 删除班级 */
    @OperLog(title = "班级管理", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        classInfoService.deleteClass(id);
        return R.ok();
    }
}