package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.User;
import com.hnau.campus.service.ExcelService;
import com.hnau.campus.service.UserService;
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
import java.util.Map;

/**
 * 学生管理接口
 */
@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
public class StudentController {

    private final UserService userService;

    private final ExcelService excelService;

    /** 学生分页列表 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Long classId) {
        return R.ok(userService.pageStudents(page, size, keyword, classId));
    }

    /** 学生详情 */
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(userService.studentDetail(id));
    }

    /** 新增学生 */
    @OperLog(title = "学生管理", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody User student) {
        userService.saveStudent(student);
        return R.ok();
    }

    /** 修改学生 */
    @OperLog(title = "学生管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody User student) {
        userService.updateStudent(id, student);
        return R.ok();
    }

    /** 删除学生 */
    @OperLog(title = "学生管理", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userService.deleteStudent(id);
        return R.ok();
    }

    /** 导出学生名单 */
    @OperLog(title = "学生管理", type = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long classId,
                       HttpServletResponse response) throws IOException {
        excelService.exportStudents(response, keyword, classId);
    }

    /** 下载学生导入模板 */
    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        excelService.writeStudentTemplate(response);
    }

    /** 导入学生 */
    @OperLog(title = "学生管理", type = BusinessType.IMPORT)
    @PostMapping("/import")
    public R<Map<String, Object>> importStudents(@RequestParam("file") MultipartFile file) throws IOException {
        return R.ok(excelService.importStudents(file));
    }
}