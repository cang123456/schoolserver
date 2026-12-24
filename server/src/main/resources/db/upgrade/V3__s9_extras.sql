-- =====================================================================
-- 平台化升级 V3（S9）：请假撤销状态字典 + 文件上传参数说明
-- 可重复执行（INSERT IGNORE）
-- 执行前需先执行 V1__platform.sql、V2__platform_data.sql
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 字典：请假状态补充「已撤销」
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status)
VALUES ('leave_status', '已撤销', 'CANCELLED', 'info', 4, 1);

UPDATE sys_dict_type SET remark = '待审批/通过/驳回/已撤销' WHERE dict_type = 'leave_status';

-- ---------------------------------------------------------------------
-- 参数：上传文件访问前缀（仅说明用途，实际目录由 application.yml 的 campus.upload.path 控制）
-- ---------------------------------------------------------------------
INSERT INTO sys_config (config_key, config_value, config_name, remark)
VALUES ('campus.upload.url-prefix', '/files', '上传文件访问前缀', '相对 context-path，静态映射见 WebMvcConfig')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), config_name = VALUES(config_name);