package com.hnau.campus.dto;

import lombok.Data;

/**
 * 选房批次启用/停用请求
 */
@Data
public class DormSessionStatusDTO {

    /** 是否启用：1启用 0停用 */
    private Integer enabled;
}
