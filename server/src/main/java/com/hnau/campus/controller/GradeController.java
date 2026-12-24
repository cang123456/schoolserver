package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.Grade;
import com.hnau.campus.service.ExcelService;
import com.hnau.campus.service.GradeService;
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
 * 成绩管理接口
 */
@RestController
@RequestMapping("/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;

    private final ExcelService excelService;

    /** 成绩分页 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String semester,
                                              @RequestParam(required = false) Long courseId,
                                              @RequestParam(required = false) Long classId) {
        return R.ok(gradeService.pageGrades(page, size, keyword, semester, courseId, classId));
    }

    /** 新增成绩 */
    @OperLog(title = "成绩管理", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody Grade grade) {
        gradeService.saveGrade(grade);
        return R.ok();
    }

    /** 修改成绩 */
    @OperLog(title = "成绩管理", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Grade grade) {
        gradeService.updateGrade(id, grade);
        return R.ok();
    }

    /** 删除成绩 */
    @OperLog(title = "成绩管理", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        gradeService.deleteGrade(id);
        return R.ok();
    }

    /** 我的成绩与汇总 */
    @GetMapping("/my")
    public R<Map<String, Object>> my() {
        return R.ok(gradeService.myGrades());
    }

    /** 成绩分析 */
    @GetMapping("/analysis")
    public R<Map<String, Object>> analysis() {
        return R.ok(gradeService.analysis());
    }

    /** 分数段分布（管理端成绩页柱状图） */
    @GetMapping("/distribution")
    public R<List<Map<String, Object>>> distribution() {
        return R.ok(gradeService.distribution());
    }

    /** 导出成绩 */
    @OperLog(title = "成绩管理", type = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String semester,
                       @RequestParam(required = false) Long courseId,
                       @RequestParam(required = false) Long classId,
                       HttpServletResponse response) throws IOException {
        excelService.exportGrades(response, keyword, semester, courseId, classId);
    }

    /** 下载成绩导入模板 */
    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        excelService.writeGradeTemplate(response);
    }

    /** 导入成绩 */
    @OperLog(title = "成绩管理", type = BusinessType.IMPORT)
    @PostMapping("/import")
    public R<Map<String, Object>> importGrades(@RequestParam("file") MultipartFile file) throws IOException {
        return R.ok(excelService.importGrades(file));
    }
}