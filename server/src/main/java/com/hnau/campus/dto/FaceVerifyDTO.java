package com.hnau.campus.dto;

import java.util.List;

/**
 * 人脸核验参数
 *
 * @param imageUrl       现场图访问地址（先调 /system/file/upload 上传）
 * @param livenessFrames 活体帧地址（L1 需要 3 帧），可空
 * @param needLiveness   是否做活体，默认跟随配置
 */
public record FaceVerifyDTO(String imageUrl, List<String> livenessFrames, Boolean needLiveness) {
}