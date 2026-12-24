package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.Grade;
import com.hnau.campus.mapper.GradeMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成绩业务
 */
@Service
public class GradeService extends ServiceImpl<GradeMapper, Grade> {

    /** 成绩分页 */
    public IPage<Map<String, Object>> pageGrades(long page, long size, String keyword, String semester,
                                                 Long courseId, Long classId) {
        return baseMapper.selectGradePage(new Page<>(page, size), keyword, semester, courseId, classId, null);
    }

    /** 新增成绩（未填绩点时按分数换算） */
    public void saveGrade(Grade grade) {
        if (grade.getStudentId() == null || grade.getCourseId() == null) {
            throw new BizException("请选择学生与课程");
        }
        if (grade.getScore() == null) {
            throw new BizException("请填写分数");
        }
        if (grade.getGpa() == null) {
            grade.setGpa(calcGpa(grade.getScore()));
        }
        grade.setId(null);
        save(grade);
    }

    /** 修改成绩 */
    public void updateGrade(Long id, Grade grade) {
        if (getById(id) == null) {
            throw new BizException("成绩记录不存在");
        }
        if (grade.getScore() != null && grade.getGpa() == null) {
            grade.setGpa(calcGpa(grade.getScore()));
        }
        grade.setId(id);
        updateById(grade);
    }

    /** 删除成绩 */
    public void deleteGrade(Long id) {
        if (getById(id) == null) {
            throw new BizException("成绩记录不存在");
        }
        removeById(id);
    }

    /** 当前学生成绩列表与汇总 */
    public Map<String, Object> myGrades() {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        List<Map<String, Object>> rows = baseMapper.selectByStudent(userId);
        BigDecimal scoreSum = BigDecimal.ZERO;
        BigDecimal gpaSum = BigDecimal.ZERO;
        BigDecimal creditSum = BigDecimal.ZERO;
        for (Map<String, Object> row : rows) {
            scoreSum = scoreSum.add(toDecimal(row.get("score")));
            gpaSum = gpaSum.add(toDecimal(row.get("gpa")));
            creditSum = creditSum.add(toDecimal(row.get("credit")));
        }
        int size = rows.size();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("avgScore", size == 0 ? 0 : scoreSum.divide(BigDecimal.valueOf(size), 1, RoundingMode.HALF_UP));
        summary.put("totalCredit", creditSum.setScale(1, RoundingMode.HALF_UP));
        summary.put("gpa", size == 0 ? 0 : gpaSum.divide(BigDecimal.valueOf(size), 2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", rows);
        result.put("summary", summary);
        result.put("avgScore", summary.get("avgScore"));
        result.put("totalCredit", summary.get("totalCredit"));
        result.put("gpa", summary.get("gpa"));
        return result;
    }

    /** 成绩分析：最近 4 个学期的绩点/均分趋势 + 分数段分布；仅管理员看全校，其余角色看本人 */
    public Map<String, Object> analysis() {
        LoginUser user = UserContext.get();
        Long studentId = user != null && !"admin".equals(user.role()) ? user.id() : null;
        List<Map<String, Object>> semesters = baseMapper.statBySemester(studentId);
        if (semesters.size() > 4) {
            semesters = semesters.subList(semesters.size() - 4, semesters.size());
        }
        List<Map<String, Object>> gpaTrend = new ArrayList<>();
        List<Map<String, Object>> scoreTrend = new ArrayList<>();
        for (Map<String, Object> row : semesters) {
            Map<String, Object> gpaItem = new LinkedHashMap<>();
            gpaItem.put("term", row.get("term"));
            gpaItem.put("gpa", row.get("gpa"));
            gpaTrend.add(gpaItem);

            Map<String, Object> scoreItem = new LinkedHashMap<>();
            scoreItem.put("term", row.get("term"));
            scoreItem.put("avgScore", row.get("avgScore"));
            scoreTrend.add(scoreItem);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gpaTrend", gpaTrend);
        result.put("scoreTrend", scoreTrend);
        result.put("distribution", distribution());
        return result;
    }

    /** 分数段分布，管理端成绩页直接使用；仅管理员看全校，其余角色看本人 */
    public List<Map<String, Object>> distribution() {
        LoginUser user = UserContext.get();
        Long studentId = user != null && !"admin".equals(user.role()) ? user.id() : null;
        Map<String, Object> raw = baseMapper.statDistribution(studentId);
        List<Map<String, Object>> distribution = new ArrayList<>();
        distribution.add(bucket("90-100", raw == null ? null : raw.get("s90")));
        distribution.add(bucket("80-89", raw == null ? null : raw.get("s80")));
        distribution.add(bucket("70-79", raw == null ? null : raw.get("s70")));
        distribution.add(bucket("60-69", raw == null ? null : raw.get("s60")));
        distribution.add(bucket("<60", raw == null ? null : raw.get("s00")));
        return distribution;
    }

    /** 分数换算绩点：1.0 ~ 5.0 */
    private BigDecimal calcGpa(BigDecimal score) {
        BigDecimal gpa = score.subtract(BigDecimal.valueOf(50)).divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
        if (gpa.compareTo(BigDecimal.valueOf(5.0)) > 0) {
            return BigDecimal.valueOf(5.0).setScale(2, RoundingMode.HALF_UP);
        }
        if (gpa.compareTo(BigDecimal.ONE) < 0) {
            return BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP);
        }
        return gpa;
    }

    private Map<String, Object> bucket(String name, Object value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", (long) toDouble(value));
        return item;
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private double toDouble(Object value) {
        return toDecimal(value).doubleValue();
    }
}