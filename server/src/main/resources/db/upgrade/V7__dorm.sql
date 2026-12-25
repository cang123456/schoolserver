-- =====================================================================
-- 宿舍随心选 V7：5 张业务表 + 后台菜单/按钮权限
-- 对应方案：设计文档/技术选型和具体实现/宿舍随心选方案.md（v2.0）
-- 说明：
--   1. 本脚本尚未执行，执行前需经用户明确授权；
--   2. 可重复执行：建表使用 IF NOT EXISTS，菜单使用 INSERT IGNORE；
--   3. 执行前需先执行 V1__platform.sql、V2__platform_data.sql；
--   4. 不影响既有演示基线数据（5 张表初始为空，默认无开放批次，需管理员创建）
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1) 宿舍楼栋
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dorm_building (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '楼栋ID',
    building_name VARCHAR(50)  NOT NULL COMMENT '楼栋名称（如 1号楼）',
    gender        VARCHAR(4)   NOT NULL DEFAULT 'MIX' COMMENT '适用性别：M男/F女/MIX混住',
    area          VARCHAR(50)  DEFAULT NULL COMMENT '区域/园区',
    floors        INT          DEFAULT NULL COMMENT '楼层数（展示用）',
    remark        VARCHAR(200) DEFAULT NULL COMMENT '备注',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    create_by     BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by     BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dorm_building_name (building_name, del_flag),
    KEY idx_dorm_building_status (status, gender)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '宿舍楼栋表';

-- ---------------------------------------------------------------------
-- 2) 宿舍房间
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dorm_room (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '房间ID',
    building_id BIGINT       NOT NULL COMMENT '楼栋ID',
    floor_no    INT          NOT NULL COMMENT '楼层',
    room_no     VARCHAR(20)  NOT NULL COMMENT '房间号（如 301）',
    room_type   VARCHAR(20)  DEFAULT 'STANDARD' COMMENT '房型：STANDARD标准间/OTHER',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    create_by   BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dorm_room_no (building_id, room_no, del_flag),
    KEY idx_dorm_room_building (building_id, floor_no, room_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '宿舍房间表';

-- ---------------------------------------------------------------------
-- 3) 宿舍床位（status 为超卖判定权威字段）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dorm_bed (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '床位ID',
    room_id     BIGINT       NOT NULL COMMENT '房间ID',
    bed_no      VARCHAR(20)  NOT NULL COMMENT '床位编号（如 1 / A）',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0空闲 1已分配 2停用',
    remark      VARCHAR(100) DEFAULT NULL COMMENT '备注（如靠窗）',
    create_by   BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dorm_bed_no (room_id, bed_no, del_flag),
    KEY idx_dorm_bed_room_status (room_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '宿舍床位表';

-- ---------------------------------------------------------------------
-- 4) 选房开放时段（状态由服务器时间实时推导，不落库）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dorm_session (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '批次ID',
    session_name VARCHAR(50)  NOT NULL COMMENT '批次名称（如 2026春季选房）',
    start_time   DATETIME     NOT NULL COMMENT '开始时间',
    end_time     DATETIME     NOT NULL COMMENT '结束时间',
    enabled      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否启用：1启用 0停用',
    remark       VARCHAR(200) DEFAULT NULL COMMENT '备注',
    create_by    BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by    BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    KEY idx_dorm_session_enabled (enabled, start_time, end_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '选房开放时段表';

-- ---------------------------------------------------------------------
-- 5) 床位分配记录
--    生成列 active_student_id / active_bed_id：仅当 status=0（有效）时取自身值，
--    其余为 NULL；MySQL 唯一索引不约束 NULL，从而历史释放记录可保留，
--    同时数据库层强制「一人最多一张有效床」「一张床最多一条有效分配」
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dorm_assignment (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分配ID',
    session_id        BIGINT       NOT NULL COMMENT '选房批次ID',
    student_id        BIGINT       NOT NULL COMMENT '学生用户ID（sys_user.id）',
    building_id       BIGINT       NOT NULL COMMENT '楼栋ID',
    room_id           BIGINT       NOT NULL COMMENT '房间ID',
    bed_id            BIGINT       NOT NULL COMMENT '床位ID',
    status            TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0有效 1已释放 2已作废',
    assigned_time     DATETIME     NOT NULL COMMENT '选房时间',
    release_time      DATETIME     DEFAULT NULL COMMENT '释放时间',
    release_reason    VARCHAR(200) DEFAULT NULL COMMENT '释放原因',
    release_by        BIGINT       DEFAULT NULL COMMENT '释放操作人',
    active_student_id BIGINT GENERATED ALWAYS AS (IF(status = 0, student_id, NULL)) STORED COMMENT '有效分配学生ID（生成列，仅 status=0 有值）',
    active_bed_id     BIGINT GENERATED ALWAYS AS (IF(status = 0, bed_id, NULL)) STORED COMMENT '有效分配床位ID（生成列，仅 status=0 有值）',
    create_by         BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by         BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dorm_assign_active_student (active_student_id),
    UNIQUE KEY uk_dorm_assign_active_bed (active_bed_id),
    KEY idx_dorm_assign_student (student_id, status),
    KEY idx_dorm_assign_bed (bed_id, status),
    KEY idx_dorm_assign_building (building_id, status),
    KEY idx_dorm_assign_session (session_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '宿舍分配记录表';

-- ---------------------------------------------------------------------
-- 6) 后台菜单与按钮权限（仅管理员角色可见）
--    目录 80 + 页面 81~85 + 按钮 811~815
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, visible, status)
VALUES
(80, 0, '宿舍管理', 'M', 'dorm', NULL, NULL, 'House', 9, 1, 1),
(81, 80, '选房概览', 'C', '/dorm/overview', 'dorm/overview/index', 'dorm:overview:view', NULL, 1, 1, 1),
(82, 80, '楼栋房间', 'C', '/dorm/resource', 'dorm/resource/index', 'dorm:resource:list', NULL, 2, 1, 1),
(83, 80, '开放时段', 'C', '/dorm/session', 'dorm/session/index', 'dorm:session:list', NULL, 3, 1, 1),
(84, 80, '导入导出', 'C', '/dorm/transfer', 'dorm/transfer/index', 'dorm:transfer:view', NULL, 4, 1, 1),
(85, 80, '分配管理', 'C', '/dorm/assignment', 'dorm/assignment/index', 'dorm:assignment:list', NULL, 5, 1, 1),
(811, 82, '床位停用', 'F', NULL, NULL, 'dorm:bed:disable', NULL, 1, 1, 1),
(812, 83, '启用时段', 'F', NULL, NULL, 'dorm:session:enable', NULL, 1, 1, 1),
(813, 85, '释放分配', 'F', NULL, NULL, 'dorm:assignment:release', NULL, 1, 1, 1),
(814, 84, '资源导入', 'F', NULL, NULL, 'dorm:import', NULL, 1, 1, 1),
(815, 84, '结果导出', 'F', NULL, NULL, 'dorm:export', NULL, 2, 1, 1);

-- 超级管理员（role_id=1）拥有全部菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu
WHERE id IN (80, 81, 82, 83, 84, 85, 811, 812, 813, 814, 815);
