package com.hnau.campus.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 密码摘要工具（演示项目使用 MD5，生产环境建议替换为 BCrypt）
 */
public final class Md5Util {

    private Md5Util() {
    }

    public static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("密码加密失败", e);
        }
    }

    public static boolean matches(String raw, String encrypted) {
        return md5(raw).equalsIgnoreCase(encrypted);
    }
}