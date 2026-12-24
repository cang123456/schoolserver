package com.hnau.campus.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解：标注在管理端写操作方法上，由 OperLogAspect 记录到 sys_oper_log
 *
 * @see com.hnau.campus.aspect.OperLogAspect
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperLog {

    /** 模块标题，如「学生管理」 */
    String title();

    /** 业务类型 */
    BusinessType type() default BusinessType.OTHER;
}