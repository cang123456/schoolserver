package com.hnau.campus.dto;

import java.util.List;

/**
 * 人脸注册参数
 *
 * @param imageUrls         连拍 3 张的访问地址（先调 /system/file/upload 上传），服务端取相似度最高的两张做双模板
 * @param imageUrl          底照地址，为空时取 imageUrls 第一张
 * @param thresholdOverride 单人阈值覆盖，弱光环境分数偏低时下调，可空
 */
public record FaceEnrollDTO(List<String> imageUrls, String imageUrl, Double thresholdOverride) {
}