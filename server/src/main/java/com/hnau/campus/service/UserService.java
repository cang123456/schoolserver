package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.LoginDTO;
import com.hnau.campus.dto.PasswordDTO;
import com.hnau.campus.dto.RegisterDTO;
import com.hnau.campus.entity.Attendance;
import com.hnau.campus.entity.ClassInfo;
import com.hnau.campus.entity.Course;
import com.hnau.campus.entity.Grade;
import com.hnau.campus.entity.LeaveApply;
import com.hnau.campus.entity.User;
import com.hnau.campus.entity.Warning;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.ClassInfoMapper;
import com.hnau.campus.mapper.CourseMapper;
import com.hnau.campus.mapper.GradeMapper;
import com.hnau.campus.mapper.LeaveApplyMapper;
import com.hnau.campus.mapper.UserMapper;
import com.hnau.campus.mapper.WarningMapper;
import com.hnau.campus.util.JwtUtil;
import com.hnau.campus.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户业务：登录、个人信息、学生与教师管理
 */
@Service
@RequiredArgsConstructor
public class UserService extends ServiceImpl<UserMapper, User> {

    private static final String DEFAULT_PASSWORD = "123456";

    /** 连续登录失败上限 */
    private static final int MAX_LOGIN_FAIL = 5;

    /** 触发上限后的锁定时长（分钟） */
    private static final long LOCK_MINUTES = 15;

    private final JwtUtil jwtUtil;
    private final ClassInfoMapper classInfoMapper;
    private final GradeMapper gradeMapper;
    private final AttendanceMapper attendanceMapper;
    private final LeaveApplyMapper leaveApplyMapper;
    private final WarningMapper warningMapper;
    private final CourseMapper courseMapper;
    private final LoginLogService loginLogService;

    /** 登录：校验账号密码与账号状态，签发令牌 */
    public Map<String, Object> login(LoginDTO dto) {
        if (dto == null || dto.username() == null || dto.password() == null) {
            throw new BizException("请输入账号和密码");
        }
        String username = dto.username().trim();
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username), false);
        if (user == null) {
            loginLogService.record(username, false, "账号不存在");
            throw new BizException("账号或密码错误");
        }
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(now)) {
            long minutes = Math.max(1, Duration.between(now, user.getLockUntil()).toMinutes() + 1);
            loginLogService.record(username, false, "账号锁定中，剩余 " + minutes + " 分钟");
            throw new BizException("账号已锁定，请 " + minutes + " 分钟后再试");
        }
        if (!PasswordUtil.matches(dto.password(), user.getPassword())) {
            handleLoginFail(user);
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            loginLogService.record(username, false, "账号已被禁用");
            throw new BizException("账号已被禁用");
        }
        upgradePassword(user, dto.password());
        loginLogService.record(username, true, "登录成功");
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole(), user.getRealName());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", baseMapper.selectUserDetail(user.getId()));
        return data;
    }

    /** 登录失败：累加失败次数，达到上限后锁定账号 */
    private void handleLoginFail(User user) {
        int failCount = user.getLoginFailCount() == null ? 0 : user.getLoginFailCount();
        int next = failCount + 1;
        LambdaUpdateWrapper<User> update = new LambdaUpdateWrapper<User>().eq(User::getId, user.getId());
        if (next >= MAX_LOGIN_FAIL) {
            update.set(User::getLoginFailCount, 0)
                    .set(User::getLockUntil, LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            loginLogService.record(user.getUsername(), false,
                    "连续密码错误" + MAX_LOGIN_FAIL + "次，账号锁定" + LOCK_MINUTES + "分钟");
        } else {
            update.set(User::getLoginFailCount, next);
            loginLogService.record(user.getUsername(), false, "密码错误（第" + next + "次）");
        }
        baseMapper.update(null, update);
    }

    /** 登录成功：失败次数与锁定状态清零；按当前策略统一密码存储形态 */
    private void upgradePassword(User user, String rawPassword) {
        LambdaUpdateWrapper<User> update = new LambdaUpdateWrapper<User>()
                .eq(User::getId, user.getId())
                .set(User::getLoginFailCount, 0)
                .set(User::getLockUntil, null);
        if (PasswordUtil.isPlainMode()) {
            // 明文模式：历史密文登录后改写为明文，便于测试阶段直接查看
            if (!rawPassword.equals(user.getPassword())) {
                update.set(User::getPassword, PasswordUtil.encode(rawPassword));
            }
        } else if (!PasswordUtil.isBcrypt(user.getPassword())) {
            update.set(User::getPassword, PasswordUtil.encode(rawPassword));
        }
        baseMapper.update(null, update);
    }

    /** 学生自助注册：角色固定为学生，密码按当前策略存储 */
    @Transactional
    public Map<String, Object> register(RegisterDTO dto) {
        if (dto == null) {
            throw new BizException("请输入注册信息");
        }
        String username = dto.username() == null ? "" : dto.username().trim();
        String password = dto.password() == null ? "" : dto.password();
        String realName = dto.realName() == null ? "" : dto.realName().trim();
        String studentNo = dto.studentNo() == null ? "" : dto.studentNo().trim();
        String phone = dto.phone() == null ? "" : dto.phone().trim();
        if (!username.matches("^[A-Za-z0-9_]{3,20}$")) {
            throw new BizException("账号需为 3~20 位字母、数字或下划线");
        }
        if (password.length() < 6 || password.length() > 20) {
            throw new BizException("密码长度需为 6~20 位");
        }
        if (dto.confirmPassword() != null && !password.equals(dto.confirmPassword())) {
            throw new BizException("两次输入的密码不一致");
        }
        if (realName.isEmpty() || realName.length() > 50) {
            throw new BizException("请输入真实姓名（不超过 50 字）");
        }
        if (studentNo.isEmpty() || studentNo.length() > 30) {
            throw new BizException("请输入学号（不超过 30 位）");
        }
        if (!phone.isEmpty() && !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BizException("手机号格式不正确");
        }
        checkUsername(username, null);
        if (count(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "student")
                .eq(User::getStudentNo, studentNo)) > 0) {
            throw new BizException("该学号已被注册");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encode(password));
        user.setRealName(realName);
        user.setStudentNo(studentNo);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setClassId(dto.classId());
        user.setRole("student");
        user.setStatus(1);
        user.setLoginFailCount(0);
        fillClassInfo(user);
        save(user);
        refreshStudentCount(user.getClassId());
        loginLogService.record(username, true, "注册新账号");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("role", user.getRole());
        return data;
    }

    /** 注册页可选班级列表（免登录） */
    public List<Map<String, Object>> registerClasses() {
        List<ClassInfo> list = classInfoMapper.selectList(
                new LambdaQueryWrapper<ClassInfo>().orderByAsc(ClassInfo::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (ClassInfo info : list) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", info.getId());
            item.put("className", info.getClassName());
            item.put("college", info.getCollege());
            item.put("major", info.getMajor());
            result.add(item);
        }
        return result;
    }

    /** 当前登录用户完整信息（含班级名称） */
    public Map<String, Object> currentInfo() {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        Map<String, Object> detail = baseMapper.selectUserDetail(userId);
        if (detail == null) {
            throw new BizException(401, "用户不存在");
        }
        return detail;
    }

    /** 修改密码 */
    public void changePassword(PasswordDTO dto) {
        if (dto == null || dto.oldPassword() == null || dto.newPassword() == null) {
            throw new BizException("请输入原密码与新密码");
        }
        if (dto.newPassword().length() < 6) {
            throw new BizException("新密码长度不能少于 6 位");
        }
        User user = getById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        if (!PasswordUtil.matches(dto.oldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        user.setPassword(PasswordUtil.encode(dto.newPassword()));
        updateById(user);
    }

    /** 学生分页 */
    public IPage<Map<String, Object>> pageStudents(long page, long size, String keyword, Long classId) {
        return baseMapper.selectStudentPage(new Page<>(page, size), keyword, classId);
    }

    /** 学生详情 */
    public Map<String, Object> studentDetail(Long id) {
        Map<String, Object> detail = baseMapper.selectUserDetail(id);
        if (detail == null) {
            throw new BizException("学生不存在");
        }
        return detail;
    }

    /** 新增学生 */
    @Transactional
    public void saveStudent(User student) {
        checkUsername(student.getUsername(), null);
        student.setId(null);
        student.setRole("student");
        student.setStatus(student.getStatus() == null ? 1 : student.getStatus());
        student.setPassword(PasswordUtil.encode(student.getPassword() == null || student.getPassword().isBlank()
                ? DEFAULT_PASSWORD : student.getPassword()));
        fillClassInfo(student);
        save(student);
        refreshStudentCount(student.getClassId());
    }

    /** 修改学生 */
    @Transactional
    public void updateStudent(Long id, User student) {
        User db = getById(id);
        if (db == null) {
            throw new BizException("学生不存在");
        }
        Long oldClassId = db.getClassId();
        checkUsername(student.getUsername(), id);
        student.setId(id);
        student.setRole("student");
        if (student.getPassword() == null || student.getPassword().isBlank()) {
            student.setPassword(null);
        } else {
            student.setPassword(PasswordUtil.encode(student.getPassword()));
        }
        fillClassInfo(student);
        updateById(student);
        refreshStudentCount(oldClassId);
        refreshStudentCount(student.getClassId());
    }

    /** 删除学生（存在成绩/考勤/请假/预警等业务数据时禁止删除，避免产生孤儿数据） */
    @Transactional
    public void deleteStudent(Long id) {
        User db = getById(id);
        if (db == null) {
            throw new BizException("学生不存在");
        }
        checkUserNoBusinessData(id, "学生");
        removeById(id);
        refreshStudentCount(db.getClassId());
    }

    /** 教师分页 */
    public IPage<Map<String, Object>> pageTeachers(long page, long size, String keyword) {
        return baseMapper.selectTeacherPage(new Page<>(page, size), keyword);
    }

    /** 新增教师 */
    public void saveTeacher(User teacher) {
        checkUsername(teacher.getUsername(), null);
        teacher.setId(null);
        teacher.setRole("teacher");
        teacher.setStatus(teacher.getStatus() == null ? 1 : teacher.getStatus());
        teacher.setPassword(PasswordUtil.encode(teacher.getPassword() == null || teacher.getPassword().isBlank()
                ? DEFAULT_PASSWORD : teacher.getPassword()));
        save(teacher);
    }

    /** 修改教师 */
    public void updateTeacher(Long id, User teacher) {
        User db = getById(id);
        if (db == null) {
            throw new BizException("教师不存在");
        }
        checkUsername(teacher.getUsername(), id);
        teacher.setId(id);
        teacher.setRole("teacher");
        if (teacher.getPassword() == null || teacher.getPassword().isBlank()) {
            teacher.setPassword(null);
        } else {
            teacher.setPassword(PasswordUtil.encode(teacher.getPassword()));
        }
        updateById(teacher);
    }

    /** 删除教师（担任班主任或任课教师时禁止删除） */
    @Transactional
    public void deleteTeacher(Long id) {
        User db = getById(id);
        if (db == null) {
            throw new BizException("教师不存在");
        }
        Long headCount = classInfoMapper.selectCount(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getHeadTeacherId, id));
        if (headCount != null && headCount > 0) {
            throw new BizException("该教师仍是班主任，请先更换班主任后再删除");
        }
        Long courseCount = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, id));
        if (courseCount != null && courseCount > 0) {
            throw new BizException("该教师仍有授课任务，请先调整课程后再删除");
        }
        removeById(id);
    }

    /** 校验用户是否已产生业务数据，存在则禁止删除 */
    private void checkUserNoBusinessData(Long userId, String roleName) {
        if (countByStudentId(gradeMapper.selectCount(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, userId))) > 0) {
            throw new BizException("该" + roleName + "已有成绩记录，无法删除");
        }
        if (countByStudentId(attendanceMapper.selectCount(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getStudentId, userId))) > 0) {
            throw new BizException("该" + roleName + "已有考勤记录，无法删除");
        }
        if (countByStudentId(leaveApplyMapper.selectCount(new LambdaQueryWrapper<LeaveApply>()
                .eq(LeaveApply::getStudentId, userId))) > 0) {
            throw new BizException("该" + roleName + "已有请假记录，无法删除");
        }
        if (countByStudentId(warningMapper.selectCount(new LambdaQueryWrapper<Warning>()
                .eq(Warning::getStudentId, userId))) > 0) {
            throw new BizException("该" + roleName + "已有预警记录，无法删除");
        }
    }

    /** 计数结果判空 */
    private long countByStudentId(Long count) {
        return count == null ? 0L : count;
    }

    /** 账号唯一性校验 */
    private void checkUsername(String username, Long excludeId) {
        if (username == null || username.isBlank()) {
            throw new BizException("登录账号不能为空");
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>().eq(User::getUsername, username.trim());
        if (excludeId != null) {
            wrapper.ne(User::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("登录账号已存在");
        }
    }

    /** 按班级补全学院与专业 */
    private void fillClassInfo(User student) {
        if (student.getClassId() == null) {
            return;
        }
        ClassInfo info = classInfoMapper.selectById(student.getClassId());
        if (info == null) {
            throw new BizException("所选班级不存在");
        }
        if (student.getCollege() == null || student.getCollege().isBlank()) {
            student.setCollege(info.getCollege());
        }
        if (student.getMajor() == null || student.getMajor().isBlank()) {
            student.setMajor(info.getMajor());
        }
    }

    /** 同步班级学生人数 */
    private void refreshStudentCount(Long classId) {
        if (classId == null) {
            return;
        }
        long total = count(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "student")
                .eq(User::getClassId, classId));
        ClassInfo patch = new ClassInfo();
        patch.setId(classId);
        patch.setStudentCount((int) total);
        classInfoMapper.updateById(patch);
    }
}