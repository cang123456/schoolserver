-- =====================================================================
-- 平台化升级 V2：角色 / 菜单 / 字典 / 参数 初始化数据
-- 可重复执行（全部使用 INSERT IGNORE 或 ON DUPLICATE KEY UPDATE）
-- 执行前需先执行 V1__platform.sql
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 角色
-- ---------------------------------------------------------------------
INSERT INTO sys_role (id, role_name, role_key, sort, status, remark)
VALUES (1, '超级管理员', 'admin', 1, 1, '拥有全部菜单与操作权限'),
       (2, '教师', 'teacher', 2, 1, '成绩录入、考勤查看、请假审批'),
       (3, '学生', 'student', 3, 1, '移动端学生权限')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), role_key = VALUES(role_key);

-- ---------------------------------------------------------------------
-- 菜单：M 目录 / C 菜单 / F 按钮
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, visible, status)
VALUES
-- 工作台
(1, 0, '工作台', 'C', '/dashboard', 'dashboard/index', 'dashboard:view', 'Odometer', 1, 1, 1),
-- 用户管理
(10, 0, '用户管理', 'M', 'user', NULL, NULL, 'User', 2, 1, 1),
(11, 10, '学生管理', 'C', '/student', 'student/index', 'system:student:list', NULL, 1, 1, 1),
(111, 11, '学生新增', 'F', NULL, NULL, 'system:student:add', NULL, 1, 1, 1),
(112, 11, '学生修改', 'F', NULL, NULL, 'system:student:edit', NULL, 2, 1, 1),
(113, 11, '学生删除', 'F', NULL, NULL, 'system:student:remove', NULL, 3, 1, 1),
(114, 11, '学生导出', 'F', NULL, NULL, 'system:student:export', NULL, 4, 1, 1),
(115, 11, '学生导入', 'F', NULL, NULL, 'system:student:import', NULL, 5, 1, 1),
(116, 11, '重置密码', 'F', NULL, NULL, 'system:student:resetPwd', NULL, 6, 1, 1),
(12, 10, '教师管理', 'C', '/teacher', 'teacher/index', 'system:teacher:list', NULL, 2, 1, 1),
(121, 12, '教师新增', 'F', NULL, NULL, 'system:teacher:add', NULL, 1, 1, 1),
(122, 12, '教师修改', 'F', NULL, NULL, 'system:teacher:edit', NULL, 2, 1, 1),
(123, 12, '教师删除', 'F', NULL, NULL, 'system:teacher:remove', NULL, 3, 1, 1),
(124, 12, '教师导出', 'F', NULL, NULL, 'system:teacher:export', NULL, 4, 1, 1),
-- 教学管理
(20, 0, '教学管理', 'M', 'teach', NULL, NULL, 'Reading', 3, 1, 1),
(21, 20, '班级管理', 'C', '/class', 'class/index', 'system:class:list', NULL, 1, 1, 1),
(211, 21, '班级新增', 'F', NULL, NULL, 'system:class:add', NULL, 1, 1, 1),
(212, 21, '班级修改', 'F', NULL, NULL, 'system:class:edit', NULL, 2, 1, 1),
(213, 21, '班级删除', 'F', NULL, NULL, 'system:class:remove', NULL, 3, 1, 1),
(22, 20, '课程管理', 'C', '/course', 'course/index', 'system:course:list', NULL, 2, 1, 1),
(221, 22, '课程新增', 'F', NULL, NULL, 'system:course:add', NULL, 1, 1, 1),
(222, 22, '课程修改', 'F', NULL, NULL, 'system:course:edit', NULL, 2, 1, 1),
(223, 22, '课程删除', 'F', NULL, NULL, 'system:course:remove', NULL, 3, 1, 1),
(23, 20, '成绩管理', 'C', '/grade', 'grade/index', 'system:grade:list', NULL, 3, 1, 1),
(231, 23, '成绩新增', 'F', NULL, NULL, 'system:grade:add', NULL, 1, 1, 1),
(232, 23, '成绩修改', 'F', NULL, NULL, 'system:grade:edit', NULL, 2, 1, 1),
(233, 23, '成绩删除', 'F', NULL, NULL, 'system:grade:remove', NULL, 3, 1, 1),
(234, 23, '成绩导出', 'F', NULL, NULL, 'system:grade:export', NULL, 4, 1, 1),
(235, 23, '成绩导入', 'F', NULL, NULL, 'system:grade:import', NULL, 5, 1, 1),
(24, 20, '教室管理', 'C', '/classroom', 'classroom/index', 'system:classroom:list', NULL, 4, 1, 1),
(241, 24, '教室新增', 'F', NULL, NULL, 'system:classroom:add', NULL, 1, 1, 1),
(242, 24, '教室修改', 'F', NULL, NULL, 'system:classroom:edit', NULL, 2, 1, 1),
(243, 24, '教室删除', 'F', NULL, NULL, 'system:classroom:remove', NULL, 3, 1, 1),
-- 考勤管理
(30, 0, '考勤管理', 'M', 'attendance', NULL, NULL, 'Calendar', 4, 1, 1),
(31, 30, '考勤记录', 'C', '/attendance/record', 'attendance/record', 'attendance:record:list', NULL, 1, 1, 1),
(311, 31, '考勤导出', 'F', NULL, NULL, 'attendance:record:export', NULL, 1, 1, 1),
(32, 30, '考勤规则', 'C', '/attendance/rule', 'attendance/rule', 'attendance:rule:list', NULL, 2, 1, 1),
(321, 32, '规则修改', 'F', NULL, NULL, 'attendance:rule:edit', NULL, 1, 1, 1),
(33, 30, '考勤报表', 'C', '/attendance/report', 'attendance/report', 'attendance:report:view', NULL, 3, 1, 1),
(331, 33, '报表导出', 'F', NULL, NULL, 'attendance:report:export', NULL, 1, 1, 1),
(34, 30, '请假审批', 'C', '/leave', 'leave/index', 'attendance:leave:list', NULL, 4, 1, 1),
(341, 34, '请假审批操作', 'F', NULL, NULL, 'attendance:leave:approve', NULL, 1, 1, 1),
-- 学生事务
(40, 0, '学生事务', 'M', 'affair', NULL, NULL, 'Bell', 5, 1, 1),
(41, 40, '学业预警', 'C', '/warning', 'warning/index', 'warning:list', NULL, 1, 1, 1),
(411, 41, '生成预警', 'F', NULL, NULL, 'warning:generate', NULL, 1, 1, 1),
(412, 41, '处理预警', 'F', NULL, NULL, 'warning:handle', NULL, 2, 1, 1),
(413, 41, '预警导出', 'F', NULL, NULL, 'warning:export', NULL, 3, 1, 1),
(42, 40, '通知公告', 'C', '/notice', 'notice/index', 'notice:list', NULL, 2, 1, 1),
(421, 42, '公告新增', 'F', NULL, NULL, 'notice:add', NULL, 1, 1, 1),
(422, 42, '公告修改', 'F', NULL, NULL, 'notice:edit', NULL, 2, 1, 1),
(423, 42, '公告删除', 'F', NULL, NULL, 'notice:remove', NULL, 3, 1, 1),
-- 系统管理
(50, 0, '系统管理', 'M', 'system', NULL, NULL, 'Setting', 6, 1, 1),
(51, 50, '角色管理', 'C', '/system/role', 'system/role/index', 'system:role:list', NULL, 1, 1, 1),
(511, 51, '角色新增', 'F', NULL, NULL, 'system:role:add', NULL, 1, 1, 1),
(512, 51, '角色修改', 'F', NULL, NULL, 'system:role:edit', NULL, 2, 1, 1),
(513, 51, '角色删除', 'F', NULL, NULL, 'system:role:remove', NULL, 3, 1, 1),
(514, 51, '分配权限', 'F', NULL, NULL, 'system:role:permi', NULL, 4, 1, 1),
(52, 50, '菜单管理', 'C', '/system/menu', 'system/menu/index', 'system:menu:list', NULL, 2, 1, 1),
(521, 52, '菜单新增', 'F', NULL, NULL, 'system:menu:add', NULL, 1, 1, 1),
(522, 52, '菜单修改', 'F', NULL, NULL, 'system:menu:edit', NULL, 2, 1, 1),
(523, 52, '菜单删除', 'F', NULL, NULL, 'system:menu:remove', NULL, 3, 1, 1),
(53, 50, '字典管理', 'C', '/system/dict', 'system/dict/index', 'system:dict:list', NULL, 3, 1, 1),
(531, 53, '字典新增', 'F', NULL, NULL, 'system:dict:add', NULL, 1, 1, 1),
(532, 53, '字典修改', 'F', NULL, NULL, 'system:dict:edit', NULL, 2, 1, 1),
(533, 53, '字典删除', 'F', NULL, NULL, 'system:dict:remove', NULL, 3, 1, 1),
(54, 50, '参数设置', 'C', '/system/config', 'system/config/index', 'system:config:list', NULL, 4, 1, 1),
(541, 54, '参数新增', 'F', NULL, NULL, 'system:config:add', NULL, 1, 1, 1),
(542, 54, '参数修改', 'F', NULL, NULL, 'system:config:edit', NULL, 2, 1, 1),
(543, 54, '参数删除', 'F', NULL, NULL, 'system:config:remove', NULL, 3, 1, 1),
(55, 50, '操作日志', 'C', '/system/oper-log', 'system/operlog/index', 'system:operlog:list', NULL, 5, 1, 1),
(551, 55, '日志导出', 'F', NULL, NULL, 'system:operlog:export', NULL, 1, 1, 1),
(56, 50, '登录日志', 'C', '/system/login-log', 'system/loginlog/index', 'system:loginlog:list', NULL, 6, 1, 1),
(57, 50, '消息中心', 'C', '/message', 'message/index', 'message:list', NULL, 7, 1, 1),
-- AI 助手 / 个人中心
(60, 0, 'AI 助手', 'C', '/ai', 'ai/index', 'ai:chat', 'MagicStick', 7, 1, 1),
(70, 0, '个人中心', 'C', '/profile', 'profile/index', 'profile:view', 'Setting', 8, 1, 1);

-- ---------------------------------------------------------------------
-- 用户-角色关联（按 sys_user.role 回填）
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
         JOIN sys_role r ON r.role_key = u.role;

-- ---------------------------------------------------------------------
-- 角色-菜单关联
-- ---------------------------------------------------------------------
-- 超级管理员：全部
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu;

-- 教师：工作台 / 教学管理-成绩 / 考勤管理（记录、报表、请假审批）/ AI / 个人中心
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (2, 1), (2, 20), (2, 23), (2, 231), (2, 232), (2, 233), (2, 234),
       (2, 30), (2, 31), (2, 33), (2, 34), (2, 341),
       (2, 60), (2, 70);

-- 学生：仅移动端接口，后台无菜单
-- （学生权限在 PermissionPolicy 中按接口白名单控制）

-- ---------------------------------------------------------------------
-- 字典
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, remark)
VALUES ('系统开关', 'sys_normal_disable', 1, '通用启用/停用'),
       ('考勤状态', 'attendance_status', 1, '签到状态'),
       ('打卡类型', 'check_type', 1, '签到/签退'),
       ('请假类型', 'leave_type', 1, '事假/病假/公假/其他'),
       ('请假状态', 'leave_status', 1, '待审批/通过/驳回'),
       ('预警类型', 'warning_type', 1, '考勤/成绩/学分'),
       ('预警级别', 'warning_level', 1, '高/中/低'),
       ('预警状态', 'warning_status', 1, '待处理/已处理'),
       ('公告类型', 'notice_type', 1, '通知/公告/制度'),
       ('消息类型', 'message_type', 1, '站内消息分类'),
       ('考试类型', 'exam_type', 1, '期中/期末/补考'),
       ('性别', 'gender', 1, '男/女');

INSERT IGNORE INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status)
VALUES ('sys_normal_disable', '正常', '1', 'primary', 1, 1),
       ('sys_normal_disable', '停用', '0', 'info', 2, 1),
       ('attendance_status', '正常', 'NORMAL', 'success', 1, 1),
       ('attendance_status', '迟到', 'LATE', 'warning', 2, 1),
       ('attendance_status', '早退', 'EARLY', 'warning', 3, 1),
       ('attendance_status', '缺勤', 'ABSENT', 'danger', 4, 1),
       ('attendance_status', '请假', 'LEAVE', 'info', 5, 1),
       ('check_type', '签到', 'IN', 'primary', 1, 1),
       ('check_type', '签退', 'OUT', 'info', 2, 1),
       ('leave_type', '事假', '事假', 'info', 1, 1),
       ('leave_type', '病假', '病假', 'warning', 2, 1),
       ('leave_type', '公假', '公假', 'primary', 3, 1),
       ('leave_type', '其他', '其他', 'info', 4, 1),
       ('leave_status', '待审批', 'PENDING', 'warning', 1, 1),
       ('leave_status', '已通过', 'APPROVED', 'success', 2, 1),
       ('leave_status', '已驳回', 'REJECTED', 'danger', 3, 1),
       ('warning_type', '考勤', '考勤', 'warning', 1, 1),
       ('warning_type', '成绩', '成绩', 'danger', 2, 1),
       ('warning_type', '学分', '学分', 'info', 3, 1),
       ('warning_level', '高', 'HIGH', 'danger', 1, 1),
       ('warning_level', '中', 'MEDIUM', 'warning', 2, 1),
       ('warning_level', '低', 'LOW', 'info', 3, 1),
       ('warning_status', '待处理', 'PENDING', 'warning', 1, 1),
       ('warning_status', '已处理', 'HANDLED', 'success', 2, 1),
       ('notice_type', '通知', '通知', 'info', 1, 1),
       ('notice_type', '公告', '公告', 'primary', 2, 1),
       ('notice_type', '制度', '制度', 'warning', 3, 1),
       ('message_type', '系统', 'SYSTEM', 'info', 1, 1),
       ('message_type', '考勤', 'ATTENDANCE', 'warning', 2, 1),
       ('message_type', '预警', 'WARNING', 'danger', 3, 1),
       ('message_type', '请假', 'LEAVE', 'primary', 4, 1),
       ('exam_type', '期中', '期中', 'info', 1, 1),
       ('exam_type', '期末', '期末', 'primary', 2, 1),
       ('exam_type', '补考', '补考', 'warning', 3, 1),
       ('gender', '男', '男', 'primary', 1, 1),
       ('gender', '女', '女', 'danger', 2, 1);

-- ---------------------------------------------------------------------
-- 参数配置
-- ---------------------------------------------------------------------
INSERT INTO sys_config (config_key, config_value, config_name, remark)
VALUES ('campus.warning.attendance-threshold', '80', '考勤达标率阈值', '低于该百分比触发考勤预警'),
       ('campus.warning.sample-min', '5', '预警最小样本数', '考勤记录少于该条数不生成预警'),
       ('campus.warning.cron', '0 0 2 * * ?', '预警定时任务表达式', '默认每天 02:00 执行'),
       ('campus.attendance.work-start', '08:00', '上课时间', '考勤默认上班时间'),
       ('campus.term.current', '2026-2027-1', '当前学期', '业务默认学期'),
       ('campus.jwt.expire-hours', '24', '令牌有效期（小时）', '登录令牌过期时间')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), config_name = VALUES(config_name);