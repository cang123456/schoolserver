package com.hnau.campus.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限标识：值形如 system:user:add，由 {@code AuthInterceptor} 结合角色-菜单授权校验
 * <p>未标注该注解的接口沿用 {@code PermissionPolicy} 的路径规则。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequiresPerm {

    /** 所需权限标识 */
    String value();
}