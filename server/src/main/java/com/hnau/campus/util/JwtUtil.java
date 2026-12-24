package com.hnau.campus.util;

import com.hnau.campus.common.LoginUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 轻量 JWT 实现（HMAC-SHA256 签名），避免引入额外三方依赖。
 * 令牌结构：base64Url(payload) + "." + base64Url(signature)
 */
@Component
public class JwtUtil {

    @Value("${campus.jwt.secret}")
    private String secret;

    @Value("${campus.jwt.expire-hours:24}")
    private long expireHours;

    public String createToken(Long userId, String username, String role, String realName) {
        long expireAt = System.currentTimeMillis() + expireHours * 3600_000L;
        String payload = userId + "|" + username + "|" + role + "|" + realName + "|" + expireAt;
        String body = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return body + "." + sign(body);
    }

    /**
     * 校验令牌，非法或过期返回 null
     */
    public LoginUser parse(String token) {
        if (token == null || !token.contains(".")) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2 || !sign(parts[0]).equals(parts[1])) {
            return null;
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        String[] fields = payload.split("\\|");
        if (fields.length < 5) {
            return null;
        }
        long expireAt = Long.parseLong(fields[4]);
        if (System.currentTimeMillis() > expireAt) {
            return null;
        }
        return new LoginUser(Long.valueOf(fields[0]), fields[1], fields[2], fields[3]);
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }
}