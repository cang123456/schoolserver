package com.hnau.campus.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 宿舍随心选配置（campus.dorm.*）
 */
@Data
@Component
@ConfigurationProperties(prefix = "campus.dorm")
public class DormProperties {

    /** 总开关：false 时宿舍相关接口统一返回 50300 */
    private boolean enabled = true;

    /** 选房限流：同一学生每秒最多提交次数 */
    private int selectRatePerSecond = 1;

    /** 选房限流：同一学生每分钟最多提交次数 */
    private int selectRatePerMinute = 10;

    /** 单次 Excel 导入最大床位数（行数） */
    private int maxBedsPerImport = 10000;

    /** 导入文件大小上限（MB） */
    private int maxImportFileMb = 2;

    /** 导入批量写入分片大小（行） */
    private int importBatchSize = 500;
}
