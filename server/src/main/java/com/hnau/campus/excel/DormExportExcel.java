package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 宿舍分配结果导出行
 */
@Data
public class DormExportExcel {

    @ColumnWidth(16)
    @ExcelProperty("楼栋")
    private String buildingName;

    @ColumnWidth(8)
    @ExcelProperty("性别")
    private String gender;

    @ColumnWidth(8)
    @ExcelProperty("楼层")
    private String floorNo;

    @ColumnWidth(12)
    @ExcelProperty("房间号")
    private String roomNo;

    @ColumnWidth(12)
    @ExcelProperty("床位编号")
    private String bedNo;

    @ColumnWidth(12)
    @ExcelProperty("床位状态")
    private String bedStatus;

    @ColumnWidth(16)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String realName;

    @ColumnWidth(18)
    @ExcelProperty("班级")
    private String className;

    @ColumnWidth(22)
    @ExcelProperty("分配时间")
    private String assignedTime;

    @ColumnWidth(20)
    @ExcelProperty("批次")
    private String sessionName;
}
