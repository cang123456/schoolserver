package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.Classroom;
import com.hnau.campus.service.ClassroomService;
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
 * 教室管理接口
 */
@RestController
@RequestMapping("/classrooms")
@RequiredArgsConstructor
public class ClassroomController {

    private final ClassroomService classroomService;

    /** 教室分页 */
    @GetMapping
    public R<IPage<Classroom>> page(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String building) {
        return R.ok(classroomService.pageClassrooms(page, size, keyword, building));
    }

    /** 空闲教室查询 */
    @GetMapping("/free")
    public R<List<Map<String, Object>>> free(@RequestParam(required = false) Integer weekday,
                                             @RequestParam(required = false) Integer startSection,
                                             @RequestParam(required = false) Integer endSection,
                                             @RequestParam(required = false) String building) {
        return R.ok(classroomService.freeClassrooms(weekday, startSection, endSection, building));
    }

    /** 教学楼列表 */
    @GetMapping("/buildings")
    public R<List<String>> buildings() {
        return R.ok(classroomService.buildings());
    }

    /** 新增教室 */
    @OperLog(title = "教室管理", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody Classroom classroom) {
        classroomService.saveClassroom(classroom);
        return R.ok();
    }

    /** 修改教室 */
    @OperLog(title = "教室管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Classroom classroom) {
        classroomService.updateClassroom(id, classroom);
        return R.ok();
    }

    /** 删除教室 */
    @OperLog(title = "教室管理", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        classroomService.deleteClassroom(id);
        return R.ok();
    }
}