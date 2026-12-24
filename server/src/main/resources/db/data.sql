-- =====================================================================
-- 河南农大智慧考勤与校园服务系统 - 初始化数据脚本
-- 依赖 schema.sql 建表；可重复执行（先清空各表）
-- 所有账号初始密码均为 123456（MD5：e10adc3949ba59abbe56e057f20f883e）
-- =====================================================================

USE hnau_campus;
SET NAMES utf8mb4;

TRUNCATE TABLE t_message;
TRUNCATE TABLE t_notice;
TRUNCATE TABLE t_warning;
TRUNCATE TABLE t_grade;
TRUNCATE TABLE t_leave;
TRUNCATE TABLE t_attendance_rule;
TRUNCATE TABLE t_attendance;
TRUNCATE TABLE t_classroom;
TRUNCATE TABLE t_course;
TRUNCATE TABLE t_class;
TRUNCATE TABLE sys_user;

-- ---------------------------------------------------------------------
-- 1. 用户：1 个管理员 + 3 个教师 + 40 个学生（id 从 5 开始）
-- ---------------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, role, gender, phone, email, avatar, college, major, class_id, student_no, title, status, create_time) VALUES
(1, 'admin', 'e10adc3949ba59abbe56e057f20f883e', '系统管理员', 'admin', '男', '13800138000', 'admin@hnau.edu.cn', NULL, '信息与管理科学学院', NULL, NULL, NULL, '系统管理员', 1, '2026-09-01 08:00:00'),
(2, 'teacher', 'e10adc3949ba59abbe56e057f20f883e', '李建国', 'teacher', '男', '13800138001', 'teacher@hnau.edu.cn', NULL, '信息与管理科学学院', NULL, NULL, 'T1001', '副教授', 1, '2026-09-01 08:00:00'),
(3, 'teacher2', 'e10adc3949ba59abbe56e057f20f883e', '王丽华', 'teacher', '女', '13800138002', 'teacher2@hnau.edu.cn', NULL, '信息与管理科学学院', NULL, NULL, 'T1002', '讲师', 1, '2026-09-01 08:00:00'),
(4, 'teacher3', 'e10adc3949ba59abbe56e057f20f883e', '张宏', 'teacher', '男', '13800138003', 'teacher3@hnau.edu.cn', NULL, '信息与管理科学学院', NULL, NULL, 'T1003', '教授', 1, '2026-09-01 08:00:00');

INSERT INTO sys_user (id, username, password, real_name, role, gender, phone, email, college, major, class_id, student_no, status, create_time) VALUES
(5, 'student', 'e10adc3949ba59abbe56e057f20f883e', '张伟', 'student', '男', '13800138005', 'student@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010101', 1, '2026-09-01 08:10:00'),
(6, 'student2', 'e10adc3949ba59abbe56e057f20f883e', '王芳', 'student', '女', '13800138006', 'student2@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010102', 1, '2026-09-01 08:10:00'),
(7, 'student3', 'e10adc3949ba59abbe56e057f20f883e', '李强', 'student', '男', '13800138007', 'student3@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010103', 1, '2026-09-01 08:10:00'),
(8, 'student4', 'e10adc3949ba59abbe56e057f20f883e', '刘洋', 'student', '男', '13800138008', 'student4@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010104', 1, '2026-09-01 08:10:00'),
(9, 'student5', 'e10adc3949ba59abbe56e057f20f883e', '陈静', 'student', '女', '13800138009', 'student5@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010105', 1, '2026-09-01 08:10:00'),
(10, 'student6', 'e10adc3949ba59abbe56e057f20f883e', '杨帆', 'student', '男', '13800138010', 'student6@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010106', 1, '2026-09-01 08:10:00'),
(11, 'student7', 'e10adc3949ba59abbe56e057f20f883e', '赵敏', 'student', '女', '13800138011', 'student7@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010107', 1, '2026-09-01 08:10:00'),
(12, 'student8', 'e10adc3949ba59abbe56e057f20f883e', '黄磊', 'student', '男', '13800138012', 'student8@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010108', 1, '2026-09-01 08:10:00'),
(13, 'student9', 'e10adc3949ba59abbe56e057f20f883e', '周涛', 'student', '男', '13800138013', 'student9@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010109', 1, '2026-09-01 08:10:00'),
(14, 'student10', 'e10adc3949ba59abbe56e057f20f883e', '吴倩', 'student', '女', '13800138014', 'student10@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 1, '2023010110', 1, '2026-09-01 08:10:00'),
(15, 'student11', 'e10adc3949ba59abbe56e057f20f883e', '徐鹏', 'student', '男', '13800138015', 'student11@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010201', 1, '2026-09-01 08:10:00'),
(16, 'student12', 'e10adc3949ba59abbe56e057f20f883e', '孙丽', 'student', '女', '13800138016', 'student12@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010202', 1, '2026-09-01 08:10:00'),
(17, 'student13', 'e10adc3949ba59abbe56e057f20f883e', '马超', 'student', '男', '13800138017', 'student13@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010203', 1, '2026-09-01 08:10:00'),
(18, 'student14', 'e10adc3949ba59abbe56e057f20f883e', '朱婷', 'student', '女', '13800138018', 'student14@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010204', 1, '2026-09-01 08:10:00'),
(19, 'student15', 'e10adc3949ba59abbe56e057f20f883e', '胡军', 'student', '男', '13800138019', 'student15@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010205', 1, '2026-09-01 08:10:00'),
(20, 'student16', 'e10adc3949ba59abbe56e057f20f883e', '郭亮', 'student', '男', '13800138020', 'student16@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010206', 1, '2026-09-01 08:10:00'),
(21, 'student17', 'e10adc3949ba59abbe56e057f20f883e', '何梅', 'student', '女', '13800138021', 'student17@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010207', 1, '2026-09-01 08:10:00'),
(22, 'student18', 'e10adc3949ba59abbe56e057f20f883e', '高翔', 'student', '男', '13800138022', 'student18@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010208', 1, '2026-09-01 08:10:00'),
(23, 'student19', 'e10adc3949ba59abbe56e057f20f883e', '林峰', 'student', '男', '13800138023', 'student19@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010209', 1, '2026-09-01 08:10:00'),
(24, 'student20', 'e10adc3949ba59abbe56e057f20f883e', '罗颖', 'student', '女', '13800138024', 'student20@hnau.edu.cn', '信息与管理科学学院', '计算机科学与技术', 2, '2023010210', 1, '2026-09-01 08:10:00'),
(25, 'student21', 'e10adc3949ba59abbe56e057f20f883e', '郑爽', 'student', '女', '13800138025', 'student21@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020101', 1, '2026-09-01 08:10:00'),
(26, 'student22', 'e10adc3949ba59abbe56e057f20f883e', '谢斌', 'student', '男', '13800138026', 'student22@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020102', 1, '2026-09-01 08:10:00'),
(27, 'student23', 'e10adc3949ba59abbe56e057f20f883e', '韩雪', 'student', '女', '13800138027', 'student23@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020103', 1, '2026-09-01 08:10:00'),
(28, 'student24', 'e10adc3949ba59abbe56e057f20f883e', '唐磊', 'student', '男', '13800138028', 'student24@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020104', 1, '2026-09-01 08:10:00'),
(29, 'student25', 'e10adc3949ba59abbe56e057f20f883e', '曹阳', 'student', '男', '13800138029', 'student25@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020105', 1, '2026-09-01 08:10:00'),
(30, 'student26', 'e10adc3949ba59abbe56e057f20f883e', '邓丽', 'student', '女', '13800138030', 'student26@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020106', 1, '2026-09-01 08:10:00'),
(31, 'student27', 'e10adc3949ba59abbe56e057f20f883e', '冯超', 'student', '男', '13800138031', 'student27@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020107', 1, '2026-09-01 08:10:00'),
(32, 'student28', 'e10adc3949ba59abbe56e057f20f883e', '曾强', 'student', '男', '13800138032', 'student28@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020108', 1, '2026-09-01 08:10:00'),
(33, 'student29', 'e10adc3949ba59abbe56e057f20f883e', '程琳', 'student', '女', '13800138033', 'student29@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020109', 1, '2026-09-01 08:10:00'),
(34, 'student30', 'e10adc3949ba59abbe56e057f20f883e', '蔡明', 'student', '男', '13800138034', 'student30@hnau.edu.cn', '信息与管理科学学院', '软件工程', 3, '2023020110', 1, '2026-09-01 08:10:00'),
(35, 'student31', 'e10adc3949ba59abbe56e057f20f883e', '潘伟', 'student', '男', '13800138035', 'student31@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030101', 1, '2026-09-01 08:10:00'),
(36, 'student32', 'e10adc3949ba59abbe56e057f20f883e', '袁媛', 'student', '女', '13800138036', 'student32@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030102', 1, '2026-09-01 08:10:00'),
(37, 'student33', 'e10adc3949ba59abbe56e057f20f883e', '于洋', 'student', '男', '13800138037', 'student33@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030103', 1, '2026-09-01 08:10:00'),
(38, 'student34', 'e10adc3949ba59abbe56e057f20f883e', '董浩', 'student', '男', '13800138038', 'student34@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030104', 1, '2026-09-01 08:10:00'),
(39, 'student35', 'e10adc3949ba59abbe56e057f20f883e', '余娜', 'student', '女', '13800138039', 'student35@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030105', 1, '2026-09-01 08:10:00'),
(40, 'student36', 'e10adc3949ba59abbe56e057f20f883e', '苏鹏', 'student', '男', '13800138040', 'student36@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030106', 1, '2026-09-01 08:10:00'),
(41, 'student37', 'e10adc3949ba59abbe56e057f20f883e', '卢静', 'student', '女', '13800138041', 'student37@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030107', 1, '2026-09-01 08:10:00'),
(42, 'student38', 'e10adc3949ba59abbe56e057f20f883e', '蒋波', 'student', '男', '13800138042', 'student38@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030108', 1, '2026-09-01 08:10:00'),
(43, 'student39', 'e10adc3949ba59abbe56e057f20f883e', '田野', 'student', '男', '13800138043', 'student39@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030109', 1, '2026-09-01 08:10:00'),
(44, 'student40', 'e10adc3949ba59abbe56e057f20f883e', '阎磊', 'student', '男', '13800138044', 'student40@hnau.edu.cn', '信息与管理科学学院', '数据科学与大数据技术', 4, '2023030110', 1, '2026-09-01 08:10:00');

-- ---------------------------------------------------------------------
-- 2. 班级（4 个，每班 10 人）
-- ---------------------------------------------------------------------
INSERT INTO t_class (id, class_name, college, major, grade_year, head_teacher_id, student_count, create_time) VALUES
(1, '计算机2301班', '信息与管理科学学院', '计算机科学与技术', 2023, 2, 10, '2026-09-01 08:00:00'),
(2, '计算机2302班', '信息与管理科学学院', '计算机科学与技术', 2023, 3, 10, '2026-09-01 08:00:00'),
(3, '软件2301班', '信息与管理科学学院', '软件工程', 2023, 4, 10, '2026-09-01 08:00:00'),
(4, '数据科学2301班', '信息与管理科学学院', '数据科学与大数据技术', 2023, 2, 10, '2026-09-01 08:00:00');

-- ---------------------------------------------------------------------
-- 3. 课程（6 门）
-- ---------------------------------------------------------------------
INSERT INTO t_course (id, course_code, course_name, teacher_id, class_id, credit, semester, weekday, start_section, end_section, classroom, create_time) VALUES
(1, 'MA1001', '高等数学', 2, 1, 4.0, '2026-2027-1', 1, 1, 2, 'A301', '2026-09-02 09:00:00'),
(2, 'CS2001', '数据结构', 3, 2, 3.5, '2026-2027-1', 2, 3, 4, 'A302', '2026-09-02 09:00:00'),
(3, 'EN1001', '大学英语', 4, 3, 3.0, '2026-2027-1', 3, 1, 2, 'B201', '2026-09-02 09:00:00'),
(4, 'CS2002', '计算机网络', 2, 4, 3.0, '2026-2027-1', 4, 5, 6, 'B202', '2026-09-02 09:00:00'),
(5, 'CS2003', '操作系统', 3, 1, 3.5, '2026-2027-1', 5, 3, 4, 'A303', '2026-09-02 09:00:00'),
(6, 'CS2004', '数据库原理', 4, 2, 3.0, '2026-2027-1', 1, 5, 6, 'B203', '2026-09-02 09:00:00');

-- ---------------------------------------------------------------------
-- 4. 教室（12 间）
-- ---------------------------------------------------------------------
INSERT INTO t_classroom (id, building, room_no, capacity, room_type, status, devices, create_time) VALUES
(1, '教学楼A', 'A301', 60, '普通教室', 1, '投影仪、空调、黑板', '2026-09-01 08:00:00'),
(2, '教学楼A', 'A302', 120, '多媒体教室', 1, '投影仪、音响、空调、电子白板', '2026-09-01 08:00:00'),
(3, '教学楼A', 'A303', 180, '多媒体教室', 1, '投影仪、音响、空调、录播设备', '2026-09-01 08:00:00'),
(4, '教学楼A', 'A304', 60, '普通教室', 1, '投影仪、空调', '2026-09-01 08:00:00'),
(5, '教学楼A', 'A401', 90, '普通教室', 1, '投影仪、空调、风扇', '2026-09-01 08:00:00'),
(6, '教学楼A', 'A402', 120, '多媒体教室', 1, '投影仪、音响、空调', '2026-09-01 08:00:00'),
(7, '教学楼B', 'B201', 60, '机房', 1, '60台电脑、投影仪、空调', '2026-09-01 08:00:00'),
(8, '教学楼B', 'B202', 90, '机房', 1, '90台电脑、投影仪、空调、交换机', '2026-09-01 08:00:00'),
(9, '教学楼B', 'B203', 60, '普通教室', 1, '投影仪、空调', '2026-09-01 08:00:00'),
(10, '教学楼B', 'B301', 120, '多媒体教室', 1, '投影仪、音响、空调', '2026-09-01 08:00:00'),
(11, '教学楼B', 'B302', 180, '多媒体教室', 1, '投影仪、音响、空调、录播设备', '2026-09-01 08:00:00'),
(12, '教学楼B', 'B303', 60, '机房', 0, '60台电脑、投影仪（检修中）', '2026-09-01 08:00:00');

-- ---------------------------------------------------------------------
-- 5. 考勤记录：40 名学生 × 最近 7 天（签到 IN），状态按取模分布
--    78% NORMAL / 10% LATE / 4% EARLY / 5% ABSENT / 3% LEAVE
-- ---------------------------------------------------------------------
INSERT INTO t_attendance (student_id, course_id, attend_date, check_type, status, check_time, location, device, remark)
SELECT x.student_id,
       co.course_id,
       DATE_SUB(CURDATE(), INTERVAL x.d DAY),
       'IN',
       CASE
           WHEN x.r < 78 THEN 'NORMAL'
           WHEN x.r < 88 THEN 'LATE'
           WHEN x.r < 92 THEN 'EARLY'
           WHEN x.r < 97 THEN 'ABSENT'
           ELSE 'LEAVE'
           END,
       CASE
           -- 缺勤、请假无签到时间
           WHEN x.r >= 92 THEN NULL
           -- 异常早到：07:50 ~ 07:59
           WHEN x.r >= 88 THEN ADDTIME(CONCAT(DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL x.d DAY), '%Y-%m-%d'), ' 07:50:00'),
                                       SEC_TO_TIME(MOD(x.student_id * 31 + x.d * 7, 600)))
           -- 迟到：规则为上班后 10 分钟算迟到，故落在 08:10 ~ 08:15
           WHEN x.r >= 78 THEN ADDTIME(CONCAT(DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL x.d DAY), '%Y-%m-%d'), ' 07:50:00'),
                                       SEC_TO_TIME(1200 + MOD(x.student_id * 7 + x.d * 13, 300)))
           -- 正常：07:50 ~ 08:09
           ELSE ADDTIME(CONCAT(DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL x.d DAY), '%Y-%m-%d'), ' 07:50:00'),
                        SEC_TO_TIME(MOD(x.student_id * 137 + x.d * 211, 1200)))
           END,
       co.classroom,
       CASE WHEN MOD(x.student_id, 2) = 0 THEN '校园WiFi' ELSE '移动端GPS' END,
       CASE WHEN x.r >= 97 THEN '已提交请假申请' ELSE NULL END
FROM (SELECT u.id AS student_id,
             u.class_id,
             n.d AS d,
             MOD(u.id + n.d * 13, 100) AS r
      FROM sys_user u
               CROSS JOIN (SELECT 0 AS d
                           UNION ALL SELECT 1
                           UNION ALL SELECT 2
                           UNION ALL SELECT 3
                           UNION ALL SELECT 4
                           UNION ALL SELECT 5
                           UNION ALL SELECT 6) n
      WHERE u.role = 'student') x
         JOIN (SELECT class_id, MIN(id) AS course_id, MIN(classroom) AS classroom
               FROM t_course
               GROUP BY class_id) co ON co.class_id = x.class_id;

-- ---------------------------------------------------------------------
-- 6. 考勤记录：每名学生 3 条签退 OUT 记录（第 1/3/5 天）
-- ---------------------------------------------------------------------
INSERT INTO t_attendance (student_id, course_id, attend_date, check_type, status, check_time, location, device, remark)
SELECT x.student_id,
       co.course_id,
       DATE_SUB(CURDATE(), INTERVAL x.d DAY),
       'OUT',
       CASE WHEN MOD(x.student_id + x.d, 12) = 0 THEN 'EARLY' ELSE 'NORMAL' END,
       CASE
           WHEN MOD(x.student_id + x.d, 12) = 0
               THEN ADDTIME(CONCAT(DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL x.d DAY), '%Y-%m-%d'), ' 15:20:00'),
                            SEC_TO_TIME(MOD(x.student_id * 3, 600)))
           ELSE ADDTIME(CONCAT(DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL x.d DAY), '%Y-%m-%d'), ' 17:30:00'),
                        SEC_TO_TIME(MOD(x.student_id * 5 + x.d, 900)))
           END,
       co.classroom,
       '校园WiFi',
       NULL
FROM (SELECT u.id AS student_id, u.class_id, n.d AS d
      FROM sys_user u
               CROSS JOIN (SELECT 1 AS d
                           UNION ALL SELECT 3
                           UNION ALL SELECT 5) n
      WHERE u.role = 'student') x
         JOIN (SELECT class_id, MIN(id) AS course_id, MIN(classroom) AS classroom
               FROM t_course
               GROUP BY class_id) co ON co.class_id = x.class_id;

-- ---------------------------------------------------------------------
-- 7. 成绩：40 名学生 × 6 门课（240 条），分数 60~99，gpa 按 (score-50)/10 计算
--    学期分散到最近 4 个学期，便于成绩趋势分析
-- ---------------------------------------------------------------------
INSERT INTO t_grade (student_id, course_id, score, gpa, exam_type, semester, create_time)
SELECT g.student_id,
       g.course_id,
       g.score,
       ROUND(LEAST(5.0, GREATEST(1.0, (g.score - 50) / 10)), 2),
       CASE WHEN MOD(g.student_id + g.course_id, 2) = 0 THEN '期末' ELSE '期中' END,
       ELT(MOD(g.student_id + g.course_id, 4) + 1,
           '2024-2025-2', '2025-2026-1', '2025-2026-2', '2026-2027-1'),
       DATE_SUB(NOW(), INTERVAL MOD(g.student_id + g.course_id, 30) DAY)
FROM (SELECT u.id AS student_id,
             c.id AS course_id,
             60 + MOD(u.id * 7 + c.id * 11, 40) AS score
      FROM sys_user u
               CROSS JOIN t_course c
      WHERE u.role = 'student') g;

-- ---------------------------------------------------------------------
-- 8. 请假申请（8 条，覆盖待审批/通过/驳回）
-- ---------------------------------------------------------------------
INSERT INTO t_leave (id, student_id, leave_type, reason, start_time, end_time, days, attachment, status, approver_id, approve_time, approve_remark, create_time) VALUES
(1, 5, '病假', '感冒发热，需到校医院就诊并休息', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1.0, NULL, 'APPROVED', 2, DATE_SUB(NOW(), INTERVAL 3 DAY), '注意休息，返校后及时销假', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 7, '事假', '家中临时有事，需回家处理', DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 1.0, NULL, 'PENDING', NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 12, '公假', '代表学院参加校运动会志愿服务', NOW(), DATE_ADD(NOW(), INTERVAL 2 DAY), 3.0, NULL, 'PENDING', NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 18, '病假', '牙周炎复诊，附医院诊断证明', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 3.0, '/upload/leave/诊断证明.jpg', 'APPROVED', 3, DATE_SUB(NOW(), INTERVAL 6 DAY), '材料齐全，准假', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(5, 22, '事假', '参加校外实习面试', DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 1 DAY), 1.0, NULL, 'PENDING', NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, 28, '其他', '参加学科竞赛集训', DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), 3.0, NULL, 'REJECTED', 4, DATE_SUB(NOW(), INTERVAL 9 DAY), '与集中实训冲突，建议调整时间', DATE_SUB(NOW(), INTERVAL 9 DAY)),
(7, 33, '病假', '急性肠胃炎，需卧床休息两天', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 3.0, '/upload/leave/病历.jpg', 'APPROVED', 2, DATE_SUB(NOW(), INTERVAL 5 DAY), '已联系家长确认', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(8, 40, '事假', '办理身份证换证业务', DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY), 1.0, NULL, 'PENDING', NULL, NULL, NULL, NOW());

-- ---------------------------------------------------------------------
-- 9. 学业预警（6 条）
-- ---------------------------------------------------------------------
INSERT INTO t_warning (id, student_id, warning_type, level, content, status, handle_remark, handle_time, create_time) VALUES
(1, 7, '考勤', 'HIGH', '本月累计迟到 5 次、缺勤 2 次，出勤率仅 78%，已触发高级预警', 'PENDING', NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 12, '成绩', 'MEDIUM', '本学期平均分 68.5，低于专业平均线 12 分，建议加强辅导', 'PENDING', NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 18, '学分', 'HIGH', '累计未通过学分达 8 分，存在延期毕业风险', 'HANDLED', '已约谈学生并制定补修计划', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(4, 22, '考勤', 'LOW', '近 7 天出现 2 次早退，请留意课堂纪律', 'PENDING', NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 30, '成绩', 'MEDIUM', '高等数学、数据结构两门课程成绩低于 70 分', 'HANDLED', '已安排学业导师一对一帮扶', DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),
(6, 38, '考勤', 'LOW', '本月请假 2 次，注意课程出勤', 'PENDING', NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------------------------------------------------------------------
-- 10. 通知公告（5 条）
-- ---------------------------------------------------------------------
INSERT INTO t_notice (id, title, content, type, publisher, publish_time, status) VALUES
(1, '关于启用智慧考勤系统的通知', '为提升课堂考勤管理效率，学校自本学期起正式启用智慧考勤系统。全体学生须通过移动端完成签到签退，签到时间为上课前 30 分钟至上课后 10 分钟，逾期记为迟到。', '通知', '系统管理员', DATE_SUB(NOW(), INTERVAL 10 DAY), 1),
(2, '第十四周教学检查安排', '第十四周将开展期中教学检查，重点检查课堂出勤率、作业完成情况与课堂纪律，请各班级提前做好准备。', '公告', '系统管理员', DATE_SUB(NOW(), INTERVAL 7 DAY), 1),
(3, '学业预警学生帮扶方案', '针对本学期学业预警学生，学院将安排学业导师进行一对一帮扶，请相关同学主动联系班主任确认帮扶安排。', '公告', '系统管理员', DATE_SUB(NOW(), INTERVAL 5 DAY), 1),
(4, '智慧考勤系统使用说明（学生版）', '一、登录系统后进入「考勤打卡」页面；二、选择定位签到或考勤签到；三、如遇定位失败可改用扫码签到；四、请假需提前在系统内提交申请。', '制度', '系统管理员', DATE_SUB(NOW(), INTERVAL 3 DAY), 1),
(5, '元旦假期放假安排（草稿）', '元旦假期放假安排正在拟定中，具体调课方案将在正式发布后通知到各班级。', '通知', '系统管理员', NOW(), 0);

-- ---------------------------------------------------------------------
-- 11. 站内消息（5 条）
-- ---------------------------------------------------------------------
INSERT INTO t_message (id, user_id, title, content, type, is_read, create_time) VALUES
(1, 5, '今日考勤提醒', '你今日尚未完成签到，请在 08:10 前完成定位签到，逾期将记为迟到。', 'ATTENDANCE', 0, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 5, '请假审批结果', '你提交的病假申请已审批通过，返校后请及时销假。', 'LEAVE', 0, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 5, '学业预警提示', '你本月出现 2 次迟到，请合理安排作息，避免影响平时成绩。', 'WARNING', 0, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 5, '系统维护通知', '智慧考勤系统将于本周日 02:00-04:00 进行版本升级，期间暂停服务。', 'SYSTEM', 1, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(5, 1, '待审批事项提醒', '当前有 4 条请假申请待审批，请及时处理。', 'LEAVE', 0, DATE_SUB(NOW(), INTERVAL 3 HOUR));

-- ---------------------------------------------------------------------
-- 12. 考勤规则（1 条）
-- ---------------------------------------------------------------------
INSERT INTO t_attendance_rule (id, rule_name, work_start, work_end, late_minutes, early_minutes, wifi_name, address, radius, enable) VALUES
(1, '默认考勤规则', '08:00:00', '17:30:00', 10, 10, 'HNAU-Campus', '河南农业大学龙子湖校区', 200, 1);