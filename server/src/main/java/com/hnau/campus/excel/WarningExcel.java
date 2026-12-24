package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 学业预警导出模型
 */
@Data
public class WarningExcel {

    @ColumnWidth(18)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String studentName;

    @ColumnWidth(20)
    @ExcelProperty("班级")
    private String className;

    @ColumnWidth(16)
    @ExcelProperty("预警类型")
    private String warningType;

    @ColumnWidth(10)
    @ExcelProperty("等级")
    private String level;

    @ColumnWidth(48)
    @ExcelProperty("预警内容")
    private String content;

    @ColumnWidth(12)
    @ExcelProperty("状态")
    private String status;

    @ColumnWidth(32)
    @ExcelProperty("处理备注")
    private String handleRemark;

    @ColumnWidth(20)
    @ExcelProperty("创建时间")
    private String createTime;
}