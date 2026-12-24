package com.hnau.campus.controller;

import com.hnau.campus.common.R;
import com.hnau.campus.dto.FaceEnrollDTO;
import com.hnau.campus.dto.FaceVerifyDTO;
import com.hnau.campus.service.FaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 人脸识别接口：状态查询、底照录入、1:1 核验
 * <p>只做参数转发与用户归属校验，推理在独立 Python 服务完成。</p>
 */
@RestController
@RequestMapping("/face")
@RequiredArgsConstructor
public class FaceController {

    private final FaceService faceService;

    /** 人脸状态（含服务可达性与是否已录入） */
    @GetMapping("/status")
    public R<Map<String, Object>> status() {
        return R.ok(faceService.status());
    }

    /** 学生录入人脸底照 */
    @PostMapping("/enroll")
    public R<Map<String, Object>> enroll(@RequestBody FaceEnrollDTO dto) {
        return R.ok(faceService.enroll(dto));
    }

    /** 人脸 1:1 核验 */
    @PostMapping("/verify")
    public R<Map<String, Object>> verify(@RequestBody FaceVerifyDTO dto) {
        return R.ok(faceService.verify(dto));
    }
}