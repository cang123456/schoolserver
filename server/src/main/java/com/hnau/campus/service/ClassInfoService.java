package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.ClassInfo;
import com.hnau.campus.entity.User;
import com.hnau.campus.mapper.ClassInfoMapper;
import com.hnau.campus.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 班级业务
 */
@Service
@RequiredArgsConstructor
public class ClassInfoService extends ServiceImpl<ClassInfoMapper, ClassInfo> {

    private final UserMapper userMapper;

    /** 班级分页（带班主任姓名） */
    public IPage<Map<String, Object>> pageClasses(long page, long size, String keyword) {
        return baseMapper.selectClassPage(new Page<>(page, size), keyword);
    }

    /** 班级下拉列表 */
    public List<Map<String, Object>> options() {
        return list(new LambdaQueryWrapper<ClassInfo>().orderByAsc(ClassInfo::getId)).stream()
                .map(item -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("id", item.getId());
                    map.put("className", item.getClassName());
                    return map;
                })
                .toList();
    }

    /** 新增班级 */
    public void saveClass(ClassInfo info) {
        info.setId(null);
        if (info.getStudentCount() == null) {
            info.setStudentCount(0);
        }
        save(info);
    }

    /** 修改班级 */
    public void updateClass(Long id, ClassInfo info) {
        if (getById(id) == null) {
            throw new BizException("班级不存在");
        }
        info.setId(id);
        updateById(info);
    }

    /** 删除班级（班级下仍有学生时不允许删除） */
    public void deleteClass(Long id) {
        Long studentCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "student")
                .eq(User::getClassId, id));
        if (studentCount != null && studentCount > 0) {
            throw new BizException("该班级下仍有学生，无法删除");
        }
        removeById(id);
    }
}