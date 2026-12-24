package com.hnau.campus.common;

/**
 * 操作日志业务类型
 */
public enum BusinessType {

    /** 新增 */
    INSERT,
    /** 修改 */
    UPDATE,
    /** 删除 */
    DELETE,
    /** 导入 */
    IMPORT,
    /** 导出 */
    EXPORT,
    /** 其它 */
    OTHER
}