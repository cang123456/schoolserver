package com.hnau.campus.common;

/**
 * 当前登录用户信息
 */
public record LoginUser(Long id, String username, String role, String realName) {
}