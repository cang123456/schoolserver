package com.hnau.campus.dto;

/**
 * 修改密码参数
 */
public record PasswordDTO(String oldPassword, String newPassword) {
}