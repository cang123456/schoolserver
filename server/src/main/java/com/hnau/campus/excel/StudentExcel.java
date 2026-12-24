package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 学生导入导出模型（模板列顺序与表头保持一致）
 */
@Data
public class StudentExcel {

    @ColumnWidth(18)
    @ExcelProperty("登录账号")
    private String username;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String realName;

    @ColumnWidth(18)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(10)
    @ExcelProperty("性别")
    private String gender;

    @ColumnWidth(20)
    @ExcelProperty("班级")
    private String className;

    @ColumnWidth(20)
    @ExcelProperty("学院")
    private String college;

    @ColumnWidth(20)
    @ExcelProperty("专业")
    private String major;

    @ColumnWidth(16)
    @ExcelProperty("手机号")
    private String phone;

    @ColumnWidth(24)
    @ExcelProperty("邮箱")
    private String email;
}