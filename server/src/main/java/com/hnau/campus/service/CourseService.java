package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.Course;
import com.hnau.campus.mapper.CourseMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 课程业务
 */
@Service
public class CourseService extends ServiceImpl<CourseMapper, Course> {

    /** 课程分页（带教师姓名、班级名称） */
    public IPage<Map<String, Object>> pageCourses(long page, long size, String keyword, String semester, Long classId) {
        return baseMapper.selectCoursePage(new Page<>(page, size), keyword, semester, classId);
    }

    /** 课程下拉列表 */
    public List<Map<String, Object>> options() {
        return baseMapper.selectCourseOptions();
    }

    /** 新增课程 */
    public void saveCourse(Course course) {
        course.setId(null);
        checkScheduleConflict(course);
        save(course);
    }

    /** 修改课程 */
    public void updateCourse(Long id, Course course) {
        if (getById(id) == null) {
            throw new BizException("课程不存在");
        }
        course.setId(id);
        checkScheduleConflict(course);
        updateById(course);
    }

    /** 删除课程 */
    public void deleteCourse(Long id) {
        if (getById(id) == null) {
            throw new BizException("课程不存在");
        }
        removeById(id);
    }

    /**
     * 排课冲突校验：同一学期、同一星期且节次区间重叠时，教室 / 班级 / 教师均不可重复占用
     * <p>节次区间按 [startSection, endSection] 闭区间判断，与前端「第 X-Y 节」展示口径一致。</p>
     */
    private void checkScheduleConflict(Course course) {
        if (course.getWeekday() == null || course.getStartSection() == null || course.getEndSection() == null) {
            return;
        }
        int start = Math.min(course.getStartSection(), course.getEndSection());
        int end = Math.max(course.getStartSection(), course.getEndSection());
        if (start < 1 || end > 12) {
            throw new BizException("节次需在 1-12 之间");
        }
        if (course.getSemester() == null || course.getSemester().isBlank()) {
            return;
        }
        List<Course> occupied = list(new LambdaQueryWrapper<Course>()
                .eq(Course::getSemester, course.getSemester())
                .eq(Course::getWeekday, course.getWeekday())
                .le(Course::getStartSection, end)
                .ge(Course::getEndSection, start)
                .ne(course.getId() != null, Course::getId, course.getId()));
        for (Course other : occupied) {
            String when = "周" + weekdayText(course.getWeekday()) + "第 " + start + "-" + end + " 节";
            if (same(course.getClassroom(), other.getClassroom())) {
                throw new BizException("排课冲突：" + other.getClassroom() + " 在" + when
                        + "已被《" + other.getCourseName() + "》占用");
            }
            if (course.getClassId() != null && course.getClassId().equals(other.getClassId())) {
                throw new BizException("排课冲突：该班级在" + when + "已有《" + other.getCourseName() + "》");
            }
            if (course.getTeacherId() != null && course.getTeacherId().equals(other.getTeacherId())) {
                throw new BizException("排课冲突：授课教师在" + when + "已有《" + other.getCourseName() + "》");
            }
        }
    }

    private boolean same(String left, String right) {
        return left != null && !left.isBlank() && left.trim().equals(right == null ? null : right.trim());
    }

    private String weekdayText(Integer weekday) {
        String[] names = {"一", "二", "三", "四", "五", "六", "日"};
        int index = weekday == null ? 0 : weekday - 1;
        return index >= 0 && index < names.length ? names[index] : String.valueOf(weekday);
    }
}