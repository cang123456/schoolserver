package com.hnau.campus.dto;

import java.util.List;

/**
 * 打卡参数
 *
 * @param checkType      打卡类型：IN 签到 / OUT 签退
 * @param location       打卡地点，可空（取考勤规则地址）
 * @param imageUrl       人脸现场图地址，未开启人脸时可为空
 * @param livenessFrames 活体帧地址，L1 活体需要 3 帧
 */
public record CheckDTO(String checkType, String location, String imageUrl, List<String> livenessFrames) {
}