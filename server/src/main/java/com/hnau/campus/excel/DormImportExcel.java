package com.hnau.campus.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 宿舍资源导入模板行（7 列）
 */
@Data
public class DormImportExcel {

    @ColumnWidth(16)
    @ExcelProperty("楼栋名称")
    private String buildingName;

    @ColumnWidth(12)
    @ExcelProperty("楼栋性别")
    private String gender;

    @ColumnWidth(12)
    @ExcelProperty("区域")
    private String area;

    @ColumnWidth(8)
    @ExcelProperty("楼层")
    private String floorNo;

    @ColumnWidth(12)
    @ExcelProperty("房间号")
    private String roomNo;

    @ColumnWidth(12)
    @ExcelProperty("床位编号")
    private String bedNo;

    @ColumnWidth(16)
    @ExcelProperty("备注")
    private String remark;
}
