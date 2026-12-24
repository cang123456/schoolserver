package com.hnau.campus.common;

/**
 * 基于 ThreadLocal 的登录用户上下文，由拦截器写入、请求结束后清理
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 获取当前用户 ID，未登录返回 null */
    public static Long userId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.id();
    }

    public static void clear() {
        HOLDER.remove();
    }
}