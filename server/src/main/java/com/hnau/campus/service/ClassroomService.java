package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.Classroom;
import com.hnau.campus.entity.Course;
import com.hnau.campus.mapper.ClassroomMapper;
import com.hnau.campus.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 教室业务
 */
@Service
@RequiredArgsConstructor
public class ClassroomService extends ServiceImpl<ClassroomMapper, Classroom> {

    private final CourseMapper courseMapper;

    /** 教室分页 */
    public IPage<Classroom> pageClassrooms(long page, long size, String keyword, String building) {
        LambdaQueryWrapper<Classroom> wrapper = new LambdaQueryWrapper<Classroom>()
                .eq(building != null && !building.isBlank(), Classroom::getBuilding, building)
                .orderByAsc(Classroom::getId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Classroom::getBuilding, keyword)
                    .or().like(Classroom::getRoomNo, keyword)
                    .or().like(Classroom::getRoomType, keyword));
        }
        return page(new Page<>(page, size), wrapper);
    }

    /** 教学楼列表 */
    public List<String> buildings() {
        return list(new LambdaQueryWrapper<Classroom>().select(Classroom::getBuilding).groupBy(Classroom::getBuilding))
                .stream().map(Classroom::getBuilding).sorted().toList();
    }

    /** 指定星期与节次下未被课程占用的教室 */
    public List<Map<String, Object>> freeClassrooms(Integer weekday, Integer startSection, Integer endSection, String building) {
        int start = startSection == null ? 1 : startSection;
        int end = endSection == null ? start : endSection;
        if (end < start) {
            throw new BizException("结束节次不能早于开始节次");
        }
        List<Classroom> rooms = list(new LambdaQueryWrapper<Classroom>()
                .eq(Classroom::getStatus, 1)
                .eq(building != null && !building.isBlank(), Classroom::getBuilding, building)
                .orderByAsc(Classroom::getBuilding)
                .orderByAsc(Classroom::getRoomNo));

        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(weekday != null, Course::getWeekday, weekday)
                .isNotNull(Course::getClassroom));
        Set<String> occupied = courses.stream()
                .filter(c -> c.getStartSection() != null && c.getEndSection() != null)
                .filter(c -> Math.max(c.getStartSection(), start) <= Math.min(c.getEndSection(), end))
                .map(Course::getClassroom)
                .collect(Collectors.toSet());

        List<Map<String, Object>> result = new ArrayList<>();
        for (Classroom room : rooms) {
            if (occupied.contains(room.getRoomNo())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", room.getId());
            item.put("building", room.getBuilding());
            item.put("roomNo", room.getRoomNo());
            item.put("capacity", room.getCapacity());
            item.put("roomType", room.getRoomType());
            item.put("devices", room.getDevices());
            item.put("statusText", "可用");
            result.add(item);
        }
        return result;
    }

    /** 新增教室 */
    public void saveClassroom(Classroom classroom) {
        classroom.setId(null);
        if (classroom.getStatus() == null) {
            classroom.setStatus(1);
        }
        save(classroom);
    }

    /** 修改教室 */
    public void updateClassroom(Long id, Classroom classroom) {
        if (getById(id) == null) {
            throw new BizException("教室不存在");
        }
        classroom.setId(id);
        updateById(classroom);
    }

    /** 删除教室 */
    public void deleteClassroom(Long id) {
        if (getById(id) == null) {
            throw new BizException("教室不存在");
        }
        removeById(id);
    }
}