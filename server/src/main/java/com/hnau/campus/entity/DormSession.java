package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 选房开放时段（状态由服务器时间实时推导，不落库）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_dorm_session")
public class DormSession extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 批次名称 */
    private String sessionName;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 是否启用：1启用 0停用 */
    private Integer enabled;

    /** 备注 */
    private String remark;
}
