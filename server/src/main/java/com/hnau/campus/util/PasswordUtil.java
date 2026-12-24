package com.hnau.campus.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.regex.Pattern;

/**
 * 密码工具：默认 BCrypt，兼容历史 MD5 摘要
 * <p>演示阶段可通过 campus.security.plain-password=true 切换为明文存储，便于测试验证；
 * 关闭开关后恢复 BCrypt。校验始终兼容明文、BCrypt 与历史 MD5 三种形态。</p>
 */
public final class PasswordUtil {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    /** BCrypt 摘要特征：$2a$ / $2b$ / $2y$ 开头，总长 60 */
    private static final Pattern BCRYPT_PATTERN = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$.{53}$");

    /** 历史 MD5 摘要特征：32 位十六进制 */
    private static final Pattern MD5_PATTERN = Pattern.compile("^[0-9a-fA-F]{32}$");

    /** 是否明文存储（由配置 PasswordConfig 启动时写入） */
    private static volatile boolean plainMode = false;

    private PasswordUtil() {
    }

    /** 设置是否使用明文存储 */
    public static void setPlainMode(boolean plain) {
        plainMode = plain;
    }

    /** 当前是否明文存储模式 */
    public static boolean isPlainMode() {
        return plainMode;
    }

    /** 生成密码存储值：明文模式下原样返回，否则生成 BCrypt 摘要 */
    public static String encode(String rawPassword) {
        if (rawPassword == null) {
            return null;
        }
        if (plainMode) {
            return rawPassword;
        }
        return ENCODER.encode(rawPassword);
    }

    /** 是否为 BCrypt 摘要 */
    public static boolean isBcrypt(String stored) {
        return stored != null && BCRYPT_PATTERN.matcher(stored).matches();
    }

    /**
     * 校验密码：兼容明文、BCrypt 摘要与历史 MD5 摘要
     *
     * @param rawPassword 明文密码
     * @param stored      数据库中的存储值
     */
    public static boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || stored == null || stored.isBlank()) {
            return false;
        }
        if (rawPassword.equals(stored)) {
            return true;
        }
        if (isBcrypt(stored)) {
            return ENCODER.matches(rawPassword, stored);
        }
        if (MD5_PATTERN.matcher(stored).matches()) {
            return Md5Util.matches(rawPassword, stored);
        }
        return false;
    }
}
