package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知公告
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_notice")
public class Notice extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 正文内容 */
    private String content;

    /** 类型：通知/公告/制度 */
    private String type;

    /** 发布人 */
    private String publisher;

    /** 发布时间 */
    private LocalDateTime publishTime;

    /** 1已发布 0草稿 */
    private Integer status;
}