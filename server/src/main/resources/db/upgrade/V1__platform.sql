-- =====================================================================
-- 平台化升级 V1：新增平台基础表 + 存量表字段扩展
-- 可重复执行（新表 IF NOT EXISTS，字段通过存储过程判断后添加）
-- 执行方式：mysql -uroot -p123456 hnau_campus < V1__platform.sql
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 角色表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    role_name   VARCHAR(32)  NOT NULL COMMENT '角色名称',
    role_key    VARCHAR(32)  NOT NULL COMMENT '角色标识：admin/teacher/student',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_key (role_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

-- ---------------------------------------------------------------------
-- 菜单/按钮表（menu_type：M 目录 / C 菜单 / F 按钮）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父菜单ID，0 为顶级',
    menu_name   VARCHAR(64)  NOT NULL COMMENT '菜单名称',
    menu_type   CHAR(1)      NOT NULL COMMENT '类型：M目录 C菜单 F按钮',
    path        VARCHAR(128) DEFAULT NULL COMMENT '路由路径',
    component   VARCHAR(128) DEFAULT NULL COMMENT '前端组件路径（views 下相对路径）',
    perms       VARCHAR(128) DEFAULT NULL COMMENT '权限标识，如 system:student:add',
    icon        VARCHAR(64)  DEFAULT NULL COMMENT '图标名称',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
    visible     TINYINT      NOT NULL DEFAULT 1 COMMENT '是否显示：1显示 0隐藏',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
    del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜单权限表';

-- ---------------------------------------------------------------------
-- 用户-角色关联表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    PRIMARY KEY (user_id, role_id),
    KEY idx_role_id (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户角色关联表';

-- ---------------------------------------------------------------------
-- 角色-菜单关联表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL COMMENT '角色ID',
    menu_id BIGINT NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (role_id, menu_id),
    KEY idx_menu_id (menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色菜单关联表';

-- ---------------------------------------------------------------------
-- 字典类型表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dict_type (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典主键',
    dict_name   VARCHAR(64)  NOT NULL COMMENT '字典名称',
    dict_type   VARCHAR(64)  NOT NULL COMMENT '字典类型标识',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dict_type (dict_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '字典类型表';

-- ---------------------------------------------------------------------
-- 字典数据表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dict_data (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典数据主键',
    dict_type   VARCHAR(64)  NOT NULL COMMENT '字典类型标识',
    dict_label  VARCHAR(64)  NOT NULL COMMENT '字典标签',
    dict_value  VARCHAR(64)  NOT NULL COMMENT '字典键值',
    tag_type    VARCHAR(16)  DEFAULT NULL COMMENT '标签颜色：success/warning/danger/info/primary',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_dict_type (dict_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '字典数据表';

-- ---------------------------------------------------------------------
-- 参数配置表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_config (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '参数主键',
    config_key   VARCHAR(64)  NOT NULL COMMENT '参数键名',
    config_value VARCHAR(255) NOT NULL COMMENT '参数键值',
    config_name  VARCHAR(64)  DEFAULT NULL COMMENT '参数名称',
    remark       VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_config_key (config_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '参数配置表';

-- ---------------------------------------------------------------------
-- 操作日志表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_oper_log (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    title          VARCHAR(64)   DEFAULT NULL COMMENT '模块标题',
    business_type  VARCHAR(16)   DEFAULT NULL COMMENT '业务类型：INSERT/UPDATE/DELETE/EXPORT/IMPORT/OTHER',
    method         VARCHAR(255)  DEFAULT NULL COMMENT '方法名称',
    request_method VARCHAR(8)    DEFAULT NULL COMMENT '请求方式',
    oper_url       VARCHAR(255)  DEFAULT NULL COMMENT '请求URL',
    oper_user_id   BIGINT        DEFAULT NULL COMMENT '操作人ID',
    oper_name      VARCHAR(64)   DEFAULT NULL COMMENT '操作人姓名',
    oper_ip        VARCHAR(64)   DEFAULT NULL COMMENT '操作IP',
    oper_param     VARCHAR(2000) DEFAULT NULL COMMENT '请求参数',
    json_result    VARCHAR(2000) DEFAULT NULL COMMENT '返回结果',
    status         TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1成功 0失败',
    error_msg      VARCHAR(1000) DEFAULT NULL COMMENT '错误信息',
    cost_time      BIGINT        DEFAULT NULL COMMENT '耗时（毫秒）',
    create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';

-- ---------------------------------------------------------------------
-- 登录日志表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_login_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    username   VARCHAR(64)  DEFAULT NULL COMMENT '登录账号',
    ip         VARCHAR(64)  DEFAULT NULL COMMENT '登录IP',
    browser    VARCHAR(128) DEFAULT NULL COMMENT '浏览器/客户端',
    status     TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1成功 0失败',
    msg        VARCHAR(255) DEFAULT NULL COMMENT '提示信息',
    login_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (id),
    KEY idx_login_time (login_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '登录日志表';

-- ---------------------------------------------------------------------
-- 存量表字段扩展（幂等：字段存在则跳过）
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS campus_add_column;
DELIMITER $$
CREATE PROCEDURE campus_add_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition VARCHAR(255))
BEGIN
    IF NOT EXISTS(SELECT 1
                  FROM information_schema.COLUMNS
                  WHERE TABLE_SCHEMA = DATABASE()
                    AND TABLE_NAME = p_table
                    AND COLUMN_NAME = p_column) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- 用户表：密码扩容 + 登录锁定 + 审计字段
ALTER TABLE sys_user
    MODIFY COLUMN password VARCHAR(100) NOT NULL COMMENT '密码（BCrypt，兼容旧 MD5）';
CALL campus_add_column('sys_user', 'remark', '`remark` VARCHAR(255) DEFAULT NULL COMMENT ''备注''');
CALL campus_add_column('sys_user', 'login_fail_count', '`login_fail_count` INT NOT NULL DEFAULT 0 COMMENT ''连续登录失败次数''');
CALL campus_add_column('sys_user', 'lock_until', '`lock_until` DATETIME DEFAULT NULL COMMENT ''锁定截止时间''');
CALL campus_add_column('sys_user', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('sys_user', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('sys_user', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('sys_user', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

-- 其余业务表：统一补齐逻辑删除与审计字段
CALL campus_add_column('t_class', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_class', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_class', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_class', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_course', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_course', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_course', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_course', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_classroom', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_classroom', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_classroom', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_classroom', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_attendance', 'create_time', '`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');
CALL campus_add_column('t_attendance', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_attendance', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_attendance', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_attendance', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_attendance_rule', 'create_time', '`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');
CALL campus_add_column('t_attendance_rule', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_attendance_rule', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_attendance_rule', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_attendance_rule', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_leave', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_leave', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_leave', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_leave', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_grade', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_grade', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_grade', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_grade', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_warning', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_warning', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_warning', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_warning', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_notice', 'create_time', '`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');
CALL campus_add_column('t_notice', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_notice', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_notice', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_notice', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

CALL campus_add_column('t_message', 'create_by', '`create_by` BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL campus_add_column('t_message', 'update_by', '`update_by` BIGINT DEFAULT NULL COMMENT ''修改人''');
CALL campus_add_column('t_message', 'update_time', '`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL campus_add_column('t_message', 'del_flag', '`del_flag` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：1已删除 0正常''');

DROP PROCEDURE IF EXISTS campus_add_column;