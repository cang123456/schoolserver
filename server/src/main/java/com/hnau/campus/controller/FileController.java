package com.hnau.campus.controller;

import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 文件上传接口
 */
@RestController
@RequestMapping("/system/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /** 上传文件（学生请假附件、证明材料等） */
    @OperLog(title = "文件上传", type = BusinessType.INSERT)
    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return R.ok(fileService.upload(file));
    }
}