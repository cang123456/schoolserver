package com.hnau.campus.dto;

/**
 * 学生自助注册请求参数
 */
public record RegisterDTO(String username, String password, String confirmPassword,
                          String realName, String studentNo, String phone, Long classId) {
}
