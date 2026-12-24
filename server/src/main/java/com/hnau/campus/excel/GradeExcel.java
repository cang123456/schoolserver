package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 成绩导入导出模型：导入按「学号 + 课程编号 + 学期 + 考试类型」定位
 */
@Data
public class GradeExcel {

    @ColumnWidth(18)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String studentName;

    @ColumnWidth(18)
    @ExcelProperty("课程编号")
    private String courseCode;

    @ColumnWidth(20)
    @ExcelProperty("课程名称")
    private String courseName;

    @ColumnWidth(10)
    @ExcelProperty("分数")
    private BigDecimal score;

    @ColumnWidth(10)
    @ExcelProperty("绩点")
    private BigDecimal gpa;

    @ColumnWidth(12)
    @ExcelProperty("考试类型")
    private String examType;

    @ColumnWidth(16)
    @ExcelProperty("学期")
    private String semester;
}