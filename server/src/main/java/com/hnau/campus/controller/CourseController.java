package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.Course;
import com.hnau.campus.service.CourseService;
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
 * 课程管理接口
 */
@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    /** 课程分页列表 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String semester,
                                              @RequestParam(required = false) Long classId) {
        return R.ok(courseService.pageCourses(page, size, keyword, semester, classId));
    }

    /** 课程下拉列表 */
    @GetMapping("/all")
    public R<List<Map<String, Object>>> all() {
        return R.ok(courseService.options());
    }

    /** 新增课程 */
    @OperLog(title = "课程管理", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody Course course) {
        courseService.saveCourse(course);
        return R.ok();
    }

    /** 修改课程 */
    @OperLog(title = "课程管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Course course) {
        courseService.updateCourse(id, course);
        return R.ok();
    }

    /** 删除课程 */
    @OperLog(title = "课程管理", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return R.ok();
    }
}