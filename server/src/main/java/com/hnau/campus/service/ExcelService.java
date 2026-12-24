package com.hnau.campus.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.ClassInfo;
import com.hnau.campus.entity.Course;
import com.hnau.campus.entity.Grade;
import com.hnau.campus.entity.User;
import com.hnau.campus.excel.AttendanceExcel;
import com.hnau.campus.excel.GradeExcel;
import com.hnau.campus.excel.StudentExcel;
import com.hnau.campus.excel.WarningExcel;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.ClassInfoMapper;
import com.hnau.campus.mapper.CourseMapper;
import com.hnau.campus.mapper.GradeMapper;
import com.hnau.campus.mapper.UserMapper;
import com.hnau.campus.mapper.WarningMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Excel 导入导出业务（EasyExcel）
 * <p>导出复用各 Mapper 的分页 SQL（单页取上限），导入逐行校验、逐行提交并汇总错误。</p>
 */
@Service
@RequiredArgsConstructor
public class ExcelService {

    /** 单次导出行数上限 */
    private static final int EXPORT_LIMIT = 10000;

    private static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final UserMapper userMapper;

    private final ClassInfoMapper classInfoMapper;

    private final CourseMapper courseMapper;

    private final GradeMapper gradeMapper;

    private final AttendanceMapper attendanceMapper;

    private final WarningMapper warningMapper;

    private final UserService userService;

    private final GradeService gradeService;

    private final DictService dictService;

    private final ConfigService configService;

    /** 导出学生名单 */
    public void exportStudents(HttpServletResponse response, String keyword, Long classId) throws IOException {
        List<Map<String, Object>> records = userMapper.selectStudentPage(new Page<>(1, EXPORT_LIMIT), keyword, classId)
                .getRecords();
        List<StudentExcel> rows = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            StudentExcel row = new StudentExcel();
            row.setUsername(str(record, "username"));
            row.setRealName(str(record, "realName"));
            row.setStudentNo(str(record, "studentNo"));
            row.setGender(genderText(str(record, "gender")));
            row.setClassName(str(record, "className"));
            row.setCollege(str(record, "college"));
            row.setMajor(str(record, "major"));
            row.setPhone(str(record, "phone"));
            row.setEmail(str(record, "email"));
            rows.add(row);
        }
        write(response, "学生名单_" + LocalDate.now(), StudentExcel.class, rows);
    }

    /** 导出成绩 */
    public void exportGrades(HttpServletResponse response, String keyword, String semester, Long courseId,
                             Long classId) throws IOException {
        List<Map<String, Object>> records = gradeMapper.selectGradePage(new Page<>(1, EXPORT_LIMIT),
                keyword, semester, courseId, classId, null).getRecords();
        List<GradeExcel> rows = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            GradeExcel row = new GradeExcel();
            row.setStudentNo(str(record, "studentNo"));
            row.setStudentName(str(record, "studentName"));
            row.setCourseCode(str(record, "courseCode"));
            row.setCourseName(str(record, "courseName"));
            row.setScore(decimal(record, "score"));
            row.setGpa(decimal(record, "gpa"));
            row.setExamType(str(record, "examType"));
            row.setSemester(str(record, "semester"));
            rows.add(row);
        }
        write(response, "成绩列表_" + LocalDate.now(), GradeExcel.class, rows);
    }

    /** 导出考勤记录 */
    public void exportAttendance(HttpServletResponse response, String keyword, String status, String checkType,
                                 LocalDate startDate, LocalDate endDate, Long courseId, Long classId)
            throws IOException {
        List<Map<String, Object>> records = attendanceMapper.selectRecordPage(new Page<>(1, EXPORT_LIMIT),
                keyword, status, checkType, startDate, endDate, courseId, classId).getRecords();
        List<AttendanceExcel> rows = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            AttendanceExcel row = new AttendanceExcel();
            row.setStudentNo(str(record, "studentNo"));
            row.setStudentName(str(record, "studentName"));
            row.setClassName(str(record, "className"));
            row.setCourseName(str(record, "courseName"));
            row.setAttendDate(str(record, "attendDate"));
            row.setCheckType(dictService.label("check_type", str(record, "checkType")));
            row.setStatus(dictService.label("attendance_status", str(record, "status")));
            row.setCheckTime(str(record, "checkTime"));
            row.setLocation(str(record, "location"));
            rows.add(row);
        }
        write(response, "考勤记录_" + LocalDate.now(), AttendanceExcel.class, rows);
    }

    /** 导出学业预警 */
    public void exportWarnings(HttpServletResponse response, String keyword, String level, String status)
            throws IOException {
        List<Map<String, Object>> records = warningMapper.selectWarningPage(new Page<>(1, EXPORT_LIMIT),
                level, status, keyword, null).getRecords();
        List<WarningExcel> rows = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            WarningExcel row = new WarningExcel();
            row.setStudentNo(str(record, "studentNo"));
            row.setStudentName(str(record, "studentName"));
            row.setClassName(str(record, "className"));
            row.setWarningType(dictService.label("warning_type", str(record, "warningType")));
            row.setLevel(dictService.label("warning_level", str(record, "level")));
            row.setContent(str(record, "content"));
            row.setStatus(dictService.label("warning_status", str(record, "status")));
            row.setHandleRemark(str(record, "handleRemark"));
            row.setCreateTime(str(record, "createTime"));
            rows.add(row);
        }
        write(response, "学业预警_" + LocalDate.now(), WarningExcel.class, rows);
    }

    /** 下载导入模板（仅表头 + 一行示例） */
    public void writeStudentTemplate(HttpServletResponse response) throws IOException {
        StudentExcel sample = new StudentExcel();
        sample.setUsername("20260001");
        sample.setRealName("张三");
        sample.setStudentNo("20260001");
        sample.setGender("男");
        sample.setClassName(firstClassName());
        sample.setCollege("信息与管理科学学院");
        sample.setMajor("计算机科学与技术");
        sample.setPhone("13800000000");
        sample.setEmail("zhangsan@example.com");
        write(response, "学生导入模板", StudentExcel.class, List.of(sample));
    }

    /** 下载成绩导入模板（课程取库中首条，便于直接试导入） */
    public void writeGradeTemplate(HttpServletResponse response) throws IOException {
        List<Course> courses = courseMapper.selectList(null);
        GradeExcel sample = new GradeExcel();
        sample.setStudentNo("20260001");
        sample.setStudentName("张三");
        sample.setCourseCode(courses.isEmpty() ? "C001" : courses.get(0).getCourseCode());
        sample.setCourseName(courses.isEmpty() ? "高等数学" : courses.get(0).getCourseName());
        sample.setScore(new BigDecimal("88"));
        sample.setExamType("期末");
        sample.setSemester(configService.get("campus.term.current", "2026-2027-1"));
        write(response, "成绩导入模板", GradeExcel.class, List.of(sample));
    }

    /** 导入学生：登录账号/姓名必填，班级按名称匹配 */
    public Map<String, Object> importStudents(MultipartFile file) throws IOException {
        List<StudentExcel> rows = read(file, StudentExcel.class);
        Map<String, Long> classMap = new LinkedHashMap<>();
        for (ClassInfo info : classInfoMapper.selectList(null)) {
            classMap.put(info.getClassName(), info.getId());
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StudentExcel row = rows.get(i);
            int rowNo = i + 2;
            try {
                if (isBlank(row.getUsername()) || isBlank(row.getRealName())) {
                    throw new BizException("登录账号与姓名不能为空");
                }
                User student = new User();
                student.setUsername(row.getUsername().trim());
                student.setRealName(row.getRealName().trim());
                student.setStudentNo(trimToNull(row.getStudentNo()));
                student.setGender(genderCode(row.getGender()));
                student.setCollege(trimToNull(row.getCollege()));
                student.setMajor(trimToNull(row.getMajor()));
                student.setPhone(trimToNull(row.getPhone()));
                student.setEmail(trimToNull(row.getEmail()));
                if (!isBlank(row.getClassName())) {
                    Long classId = classMap.get(row.getClassName().trim());
                    if (classId == null) {
                        throw new BizException("班级不存在：" + row.getClassName().trim());
                    }
                    student.setClassId(classId);
                }
                userService.saveStudent(student);
                success++;
            } catch (Exception e) {
                errors.add("第" + rowNo + "行：" + message(e));
            }
        }
        return result(success, rows.size(), errors);
    }

    /** 导入成绩：学号 + 课程编号 + 学期 + 考试类型唯一 */
    public Map<String, Object> importGrades(MultipartFile file) throws IOException {
        List<GradeExcel> rows = read(file, GradeExcel.class);
        Map<String, Long> studentMap = new LinkedHashMap<>();
        for (User user : userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, "student"))) {
            if (user.getStudentNo() != null) {
                studentMap.put(user.getStudentNo(), user.getId());
            }
        }
        Map<String, Long> courseMap = new LinkedHashMap<>();
        for (Course course : courseMapper.selectList(null)) {
            courseMap.put(course.getCourseCode(), course.getId());
        }
        String defaultSemester = configService.get("campus.term.current", "2026-2027-1");
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            GradeExcel row = rows.get(i);
            int rowNo = i + 2;
            try {
                Long studentId = studentMap.get(trimToNull(row.getStudentNo()));
                if (studentId == null) {
                    throw new BizException("学号不存在：" + row.getStudentNo());
                }
                Long courseId = courseMap.get(trimToNull(row.getCourseCode()));
                if (courseId == null) {
                    throw new BizException("课程编号不存在：" + row.getCourseCode());
                }
                if (row.getScore() == null) {
                    throw new BizException("分数不能为空");
                }
                String semester = isBlank(row.getSemester()) ? defaultSemester : row.getSemester().trim();
                String examType = isBlank(row.getExamType()) ? "期末" : row.getExamType().trim();
                Long exists = gradeMapper.selectCount(new LambdaQueryWrapper<Grade>()
                        .eq(Grade::getStudentId, studentId)
                        .eq(Grade::getCourseId, courseId)
                        .eq(Grade::getSemester, semester)
                        .eq(Grade::getExamType, examType));
                if (exists != null && exists > 0) {
                    throw new BizException("该学生本学期同类型成绩已存在，请勿重复导入");
                }
                Grade grade = new Grade();
                grade.setStudentId(studentId);
                grade.setCourseId(courseId);
                grade.setScore(row.getScore());
                grade.setGpa(row.getGpa());
                grade.setSemester(semester);
                grade.setExamType(examType);
                gradeService.saveGrade(grade);
                success++;
            } catch (Exception e) {
                errors.add("第" + rowNo + "行：" + message(e));
            }
        }
        return result(success, rows.size(), errors);
    }

    /** 读取 Excel 数据行 */
    private <T> List<T> read(MultipartFile file, Class<T> clazz) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要导入的 Excel 文件");
        }
        return EasyExcel.read(file.getInputStream()).head(clazz).sheet().doReadSync();
    }

    /** 写出 Excel 到响应流 */
    private <T> void write(HttpServletResponse response, String fileName, Class<T> clazz, List<T> rows)
            throws IOException {
        response.setContentType(CONTENT_TYPE);
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded + ".xlsx");
        EasyExcel.write(response.getOutputStream(), clazz).sheet("数据").doWrite(rows);
    }

    /** 导入结果 */
    private Map<String, Object> result(int success, int total, List<String> errors) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("success", success);
        result.put("fail", errors.size());
        result.put("errors", errors);
        return result;
    }

    private String firstClassName() {
        List<ClassInfo> classes = classInfoMapper.selectList(null);
        return classes.isEmpty() ? "计算机2301" : classes.get(0).getClassName();
    }

    private String str(Map<String, Object> record, String key) {
        Object value = record.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private BigDecimal decimal(Map<String, Object> record, String key) {
        Object value = record.get(key);
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal ? (BigDecimal) value : new BigDecimal(String.valueOf(value));
    }

    private String genderText(String code) {
        if ("F".equalsIgnoreCase(code)) {
            return "女";
        }
        if ("M".equalsIgnoreCase(code)) {
            return "男";
        }
        return code;
    }

    private String genderCode(String text) {
        if (isBlank(text)) {
            return "M";
        }
        String value = text.trim();
        if ("女".equals(value) || "F".equalsIgnoreCase(value)) {
            return "F";
        }
        return "M";
    }

    private String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String message(Exception e) {
        String msg = e.getMessage();
        return isBlank(msg) ? "数据格式不正确" : msg;
    }
}