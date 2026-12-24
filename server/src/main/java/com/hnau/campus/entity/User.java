package com.hnau.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户（管理员 / 教师 / 学生）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class User extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号 */
    private String username;

    /** 密码（BCrypt，兼容旧 MD5） */
    private String password;

    /** 姓名 */
    private String realName;

    /** 角色：admin/teacher/student */
    private String role;

    private String gender;

    private String phone;

    private String email;

    private String avatar;

    /** 所属学院 */
    private String college;

    /** 专业 */
    private String major;

    /** 班级ID */
    private Long classId;

    /** 学号 / 工号 */
    private String studentNo;

    /** 职称（教师） */
    private String title;

    /** 1正常 0禁用 */
    private Integer status;

    /** 连续登录失败次数 */
    private Integer loginFailCount;

    /** 锁定截止时间 */
    private LocalDateTime lockUntil;

    /** 备注 */
    private String remark;
}