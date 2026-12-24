package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.dto.HandleDTO;
import com.hnau.campus.service.ExcelService;
import com.hnau.campus.service.WarningService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

/**
 * 学业预警接口
 */
@RestController
@RequestMapping("/warnings")
@RequiredArgsConstructor
public class WarningController {

    private final WarningService warningService;

    private final ExcelService excelService;

    /** 预警分页 */
    @GetMapping
    public R<IPage<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String level,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String keyword) {
        return R.ok(warningService.pageWarnings(page, size, level, status, keyword));
    }

    /** 处理预警 */
    @OperLog(title = "学业预警", type = BusinessType.UPDATE)
    @PutMapping("/{id}/handle")
    public R<Void> handle(@PathVariable Long id, @RequestBody HandleDTO dto) {
        warningService.handle(id, dto);
        return R.ok();
    }

    /** 我的预警 */
    @GetMapping("/my")
    public R<Map<String, Object>> my() {
        return R.ok(warningService.myWarnings());
    }

    /** 手动触发生成学业预警（定时任务每日也会执行） */
    @OperLog(title = "学业预警", type = BusinessType.OTHER)
    @PostMapping("/generate")
    public R<Map<String, Object>> generate() {
        return R.ok(warningService.generate());
    }

    /** 导出学业预警 */
    @OperLog(title = "学业预警", type = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String level,
                       @RequestParam(required = false) String status,
                       HttpServletResponse response) throws IOException {
        excelService.exportWarnings(response, keyword, level, status);
    }
}