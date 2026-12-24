-- =====================================================================
-- 人脸识别升级 V4：底照表 + 核验日志 + 考勤两列
-- 可重复执行：建表用 IF NOT EXISTS，加列先查 INFORMATION_SCHEMA
-- 执行前需先执行 V1__platform.sql、V2__platform_data.sql
-- 演示基线不受影响：t_face_profile / t_face_verify_log 初始为空，考勤仍 400 条
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 人脸底照表（一人一条）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_face_profile (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '底照ID',
    user_id            BIGINT       NOT NULL COMMENT '用户ID（sys_user.id）',
    image_url          VARCHAR(255) DEFAULT NULL COMMENT '底照访问地址',
    feature            LONGTEXT     NOT NULL COMMENT '512 维特征，JSON 数组文本',
    threshold_override DECIMAL(4, 3) DEFAULT NULL COMMENT '单人阈值覆盖，空则用全局阈值',
    quality            DECIMAL(5, 2) DEFAULT NULL COMMENT '注册质量分（0-100）',
    templ_count        TINYINT      NOT NULL DEFAULT 1 COMMENT '双模板实际使用张数（1 或 2）',
    provider           VARCHAR(16)  DEFAULT 'w600k_mbf' COMMENT '特征模型标识',
    status             TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1生效 0停用',
    create_by          BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time        DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by          BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag           TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    UNIQUE KEY uk_face_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '人脸底照表';

-- ---------------------------------------------------------------------
-- 人脸核验日志表：阈值调参与纠纷复盘依据
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_face_verify_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    user_id    BIGINT       NOT NULL COMMENT '发起人ID',
    scene      VARCHAR(16)  NOT NULL COMMENT '场景：enroll注册/verify核验/check打卡',
    score      DECIMAL(5, 4) DEFAULT NULL COMMENT '相似度分数（0-1）',
    threshold  DECIMAL(5, 4) DEFAULT NULL COMMENT '当次阈值',
    passed     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否通过：1通过 0未通过',
    liveness   VARCHAR(16)  DEFAULT NULL COMMENT '活体结果：passed/failed/skipped',
    reason     VARCHAR(32)  DEFAULT NULL COMMENT '失败短码',
    latency_ms INT          DEFAULT NULL COMMENT '服务耗时（毫秒）',
    create_by  BIGINT       DEFAULT NULL COMMENT '创建人',
    create_time DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by  BIGINT       DEFAULT NULL COMMENT '修改人',
    update_time DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    del_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    PRIMARY KEY (id),
    KEY idx_face_log_user (user_id, scene),
    KEY idx_face_log_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '人脸核验日志表';

-- ---------------------------------------------------------------------
-- 考勤记录追加两列（幂等）
-- ---------------------------------------------------------------------
SET @has_photo_url := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_attendance' AND COLUMN_NAME = 'photo_url');
SET @sql := IF(@has_photo_url = 0,
    'ALTER TABLE t_attendance ADD COLUMN photo_url VARCHAR(255) NULL COMMENT ''人脸打卡照片''',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_face_score := (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_attendance' AND COLUMN_NAME = 'face_score');
SET @sql := IF(@has_face_score = 0,
    'ALTER TABLE t_attendance ADD COLUMN face_score DECIMAL(5, 2) NULL COMMENT ''人脸相似度分（0-100）''',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;