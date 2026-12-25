package com.hnau.campus.dto;

import lombok.Data;

/**
 * 释放分配请求
 */
@Data
public class DormReleaseDTO {

    /** 释放原因（必填） */
    private String reason;
}
