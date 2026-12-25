package com.hnau.campus.dto;

import lombok.Data;

/**
 * 选房请求
 */
@Data
public class DormSelectDTO {

    /** 目标床位ID（楼栋/房间/性别由服务端反查，不信任前端其他字段） */
    private Long bedId;
}
