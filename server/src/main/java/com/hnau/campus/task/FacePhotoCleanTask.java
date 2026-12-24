package com.hnau.campus.task;

import com.hnau.campus.service.FaceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 人脸打卡照片留存清理：每日按留存天数删除过期照片并清空引用
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FacePhotoCleanTask {

    private final FaceService faceService;

    /** 默认每日 03:30 执行，可用 CAMPUS_FACE_CLEAN_CRON 覆盖 */
    @Scheduled(cron = "${campus.face.clean-cron:0 30 3 * * ?}")
    public void clean() {
        try {
            faceService.cleanExpiredPhotos();
        } catch (Exception e) {
            log.warn("人脸照片清理任务异常：{}", e.getMessage());
        }
    }
}