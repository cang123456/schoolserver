package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 考勤记录导出模型
 */
@Data
public class AttendanceExcel {

    @ColumnWidth(18)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String studentName;

    @ColumnWidth(20)
    @ExcelProperty("班级")
    private String className;

    @ColumnWidth(20)
    @ExcelProperty("课程")
    private String courseName;

    @ColumnWidth(14)
    @ExcelProperty("日期")
    private String attendDate;

    @ColumnWidth(12)
    @ExcelProperty("打卡类型")
    private String checkType;

    @ColumnWidth(12)
    @ExcelProperty("状态")
    private String status;

    @ColumnWidth(20)
    @ExcelProperty("打卡时间")
    private String checkTime;

    @ColumnWidth(24)
    @ExcelProperty("地点")
    private String location;
}