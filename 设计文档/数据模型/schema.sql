-- =====================================================================
-- 河南农大智慧考勤与校园服务系统 - 数据库结构脚本（MySQL 8，兼容 5.7）
-- 可重复执行：先删除同名表再重建
-- 执行方式：mysql -uroot -p < schema.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS hnau_campus DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE hnau_campus;

SET NAMES utf8mb4;

DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS t_class;
DROP TABLE IF EXISTS t_course;
DROP TABLE IF EXISTS t_classroom;
DROP TABLE IF EXISTS t_attendance;
DROP TABLE IF EXISTS t_attendance_rule;
DROP TABLE IF EXISTS t_leave;
DROP TABLE IF EXISTS t_grade;
DROP TABLE IF EXISTS t_warning;
DROP TABLE IF EXISTS t_notice;
DROP TABLE IF EXISTS t_message;

-- ---------------------------------------------------------------------
-- 用户表：管理员 / 教师 / 学生 共用（按 role 区分）
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(64)  NOT NULL COMMENT '密码（MD5 摘要）',
    real_name   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    role        VARCHAR(20)  NOT NULL DEFAULT 'student' COMMENT '角色：admin管理员/teacher教师/student学生',
    gender      VARCHAR(4)   DEFAULT '男' COMMENT '性别',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(64)  DEFAULT NULL COMMENT '邮箱',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    college     VARCHAR(64)  DEFAULT NULL COMMENT '所属学院',
    major       VARCHAR(64)  DEFAULT NULL COMMENT '专业（学生）',
    class_id    BIGINT       DEFAULT NULL COMMENT '所属班级ID（学生）',
    student_no  VARCHAR(32)  DEFAULT NULL COMMENT '学号（学生）/ 工号（教师）',
    title       VARCHAR(32)  DEFAULT NULL COMMENT '职称（教师）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_role (role),
    KEY idx_class_id (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表（管理员/教师/学生）';

-- ---------------------------------------------------------------------
-- 班级表
-- ---------------------------------------------------------------------
CREATE TABLE t_class (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '班级ID',
    class_name      VARCHAR(64) NOT NULL COMMENT '班级名称',
    college         VARCHAR(64) DEFAULT NULL COMMENT '所属学院',
    major           VARCHAR(64) DEFAULT NULL COMMENT '专业',
    grade_year      INT         DEFAULT NULL COMMENT '年级（入学年份）',
    head_teacher_id BIGINT      DEFAULT NULL COMMENT '班主任ID（sys_user.id）',
    student_count   INT         NOT NULL DEFAULT 0 COMMENT '学生人数',
    create_time     DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_head_teacher (head_teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '班级表';

-- ---------------------------------------------------------------------
-- 课程表
-- ---------------------------------------------------------------------
CREATE TABLE t_course (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '课程ID',
    course_code   VARCHAR(32)  NOT NULL COMMENT '课程编号',
    course_name   VARCHAR(64)  NOT NULL COMMENT '课程名称',
    teacher_id    BIGINT       DEFAULT NULL COMMENT '授课教师ID',
    class_id      BIGINT       DEFAULT NULL COMMENT '上课班级ID',
    credit        DECIMAL(3, 1) NOT NULL DEFAULT 0.0 COMMENT '学分',
    semester      VARCHAR(32)  DEFAULT NULL COMMENT '学期，如 2026-2027-1',
    weekday       TINYINT      DEFAULT NULL COMMENT '星期：1-7',
    start_section TINYINT      DEFAULT NULL COMMENT '开始节次',
    end_section   TINYINT      DEFAULT NULL COMMENT '结束节次',
    classroom     VARCHAR(64)  DEFAULT NULL COMMENT '上课教室（room_no）',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_teacher_id (teacher_id),
    KEY idx_class_id (class_id),
    KEY idx_weekday (weekday)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程表';

-- ---------------------------------------------------------------------
-- 教室表
-- ---------------------------------------------------------------------
CREATE TABLE t_classroom (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '教室ID',
    building    VARCHAR(32)  NOT NULL COMMENT '教学楼',
    room_no     VARCHAR(32)  NOT NULL COMMENT '教室号',
    capacity    INT          NOT NULL DEFAULT 60 COMMENT '容量（座位数）',
    room_type   VARCHAR(32)  DEFAULT '普通教室' COMMENT '教室类型：普通教室/多媒体教室/机房',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1可用 0停用',
    devices     VARCHAR(255) DEFAULT NULL COMMENT '设备说明',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_building (building)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '教室表';

-- ---------------------------------------------------------------------
-- 考勤记录表
-- ---------------------------------------------------------------------
CREATE TABLE t_attendance (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '考勤记录ID',
    student_id  BIGINT       NOT NULL COMMENT '学生ID（sys_user.id）',
    course_id   BIGINT       DEFAULT NULL COMMENT '课程ID（可为空，表示日常打卡）',
    attend_date DATE         NOT NULL COMMENT '考勤日期',
    check_type  VARCHAR(8)   NOT NULL DEFAULT 'IN' COMMENT '打卡类型：IN签到/OUT签退',
    status      VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL正常/LATE迟到/EARLY早退/ABSENT缺勤/LEAVE请假',
    check_time  DATETIME     DEFAULT NULL COMMENT '打卡时间',
    location    VARCHAR(128) DEFAULT NULL COMMENT '打卡地点',
    device      VARCHAR(64)  DEFAULT NULL COMMENT '打卡设备/方式',
    photo_url   VARCHAR(255) DEFAULT NULL COMMENT '人脸打卡照片',
    face_score  DECIMAL(5, 2) DEFAULT NULL COMMENT '人脸相似度分（0-100）',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_stu_date (student_id, attend_date),
    KEY idx_date (attend_date),
    KEY idx_course_id (course_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '考勤记录表';

-- ---------------------------------------------------------------------
-- 考勤规则表
-- ---------------------------------------------------------------------
CREATE TABLE t_attendance_rule (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '规则ID',
    rule_name     VARCHAR(64)  NOT NULL COMMENT '规则名称',
    work_start    TIME         NOT NULL DEFAULT '08:00:00' COMMENT '上班（上课）时间',
    work_end      TIME         NOT NULL DEFAULT '17:30:00' COMMENT '下班（下课）时间',
    late_minutes  INT          NOT NULL DEFAULT 10 COMMENT '允许迟到分钟数',
    early_minutes INT          NOT NULL DEFAULT 10 COMMENT '允许早退分钟数',
    wifi_name     VARCHAR(64)  DEFAULT NULL COMMENT '考勤WiFi名称',
    address       VARCHAR(128) DEFAULT NULL COMMENT '考勤地点',
    radius        INT          NOT NULL DEFAULT 200 COMMENT '定位半径（米）',
    enable        TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '考勤规则表';

-- ---------------------------------------------------------------------
-- 请假申请表
-- ---------------------------------------------------------------------
CREATE TABLE t_leave (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '请假ID',
    student_id     BIGINT       NOT NULL COMMENT '学生ID',
    leave_type     VARCHAR(32)  NOT NULL COMMENT '请假类型：事假/病假/公假/其他',
    reason         VARCHAR(500) DEFAULT NULL COMMENT '请假事由',
    start_time     DATETIME     NOT NULL COMMENT '开始时间',
    end_time       DATETIME     NOT NULL COMMENT '结束时间',
    days           DECIMAL(4, 1) NOT NULL DEFAULT 1.0 COMMENT '请假天数',
    attachment     VARCHAR(255) DEFAULT NULL COMMENT '附件地址',
    status         VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待审批/APPROVED通过/REJECTED驳回',
    approver_id    BIGINT       DEFAULT NULL COMMENT '审批人ID',
    approve_time   DATETIME     DEFAULT NULL COMMENT '审批时间',
    approve_remark VARCHAR(500) DEFAULT NULL COMMENT '审批意见',
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (id),
    KEY idx_student_id (student_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '请假申请表';

-- ---------------------------------------------------------------------
-- 成绩表
-- ---------------------------------------------------------------------
CREATE TABLE t_grade (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '成绩ID',
    student_id  BIGINT       NOT NULL COMMENT '学生ID',
    course_id   BIGINT       NOT NULL COMMENT '课程ID',
    score       DECIMAL(5, 1) NOT NULL DEFAULT 0.0 COMMENT '分数',
    gpa         DECIMAL(3, 2) NOT NULL DEFAULT 0.00 COMMENT '绩点',
    exam_type   VARCHAR(32)  DEFAULT '期末' COMMENT '考试类型：期中/期末/补考',
    semester    VARCHAR(32)  DEFAULT NULL COMMENT '学期',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_student_id (student_id),
    KEY idx_course_id (course_id),
    KEY idx_semester (semester)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '成绩表';

-- ---------------------------------------------------------------------
-- 学业预警表
-- ---------------------------------------------------------------------
CREATE TABLE t_warning (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '预警ID',
    student_id    BIGINT       NOT NULL COMMENT '学生ID',
    warning_type  VARCHAR(32)  NOT NULL COMMENT '预警类型：考勤/成绩/学分',
    level         VARCHAR(16)  NOT NULL DEFAULT 'LOW' COMMENT '预警级别：HIGH高/MEDIUM中/LOW低',
    content       VARCHAR(500) DEFAULT NULL COMMENT '预警内容',
    status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态：PENDING待处理/HANDLED已处理',
    handle_remark VARCHAR(500) DEFAULT NULL COMMENT '处理意见',
    handle_time   DATETIME     DEFAULT NULL COMMENT '处理时间',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '预警时间',
    PRIMARY KEY (id),
    KEY idx_student_id (student_id),
    KEY idx_level (level),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学业预警表';

-- ---------------------------------------------------------------------
-- 通知公告表
-- ---------------------------------------------------------------------
CREATE TABLE t_notice (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    title        VARCHAR(128) NOT NULL COMMENT '标题',
    content      TEXT        COMMENT '正文内容',
    type         VARCHAR(32) DEFAULT '通知' COMMENT '类型：通知/公告/制度',
    publisher    VARCHAR(64) DEFAULT NULL COMMENT '发布人',
    publish_time DATETIME    DEFAULT NULL COMMENT '发布时间',
    status       TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1已发布 0草稿',
    PRIMARY KEY (id),
    KEY idx_publish_time (publish_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '通知公告表';

-- ---------------------------------------------------------------------
-- 站内消息表
-- ---------------------------------------------------------------------
CREATE TABLE t_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    user_id     BIGINT       NOT NULL COMMENT '接收人ID',
    title       VARCHAR(128) NOT NULL COMMENT '消息标题',
    content     VARCHAR(1000) DEFAULT NULL COMMENT '消息内容',
    type        VARCHAR(32)  DEFAULT 'SYSTEM' COMMENT '消息类型：SYSTEM系统/ATTENDANCE考勤/WARNING预警/LEAVE请假',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：1已读 0未读',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内消息表';

-- ---------------------------------------------------------------------
-- 人脸底照表（一人一条，特征由独立 Python 服务计算）
-- ---------------------------------------------------------------------
CREATE TABLE t_face_profile (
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
-- 人脸核验日志表
-- ---------------------------------------------------------------------
CREATE TABLE t_face_verify_log (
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