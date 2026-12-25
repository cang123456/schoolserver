package com.hnau.campus.dto;

import lombok.Data;

/**
 * 床位停用/启用请求
 */
@Data
public class DormBedStatusDTO {

    /** 目标状态：0空闲（启用） 2停用 */
    private Integer status;
}
