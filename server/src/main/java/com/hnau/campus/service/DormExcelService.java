package com.hnau.campus.service;

import com.alibaba.excel.EasyExcel;
import com.hnau.campus.common.BizException;
import com.hnau.campus.config.DormProperties;
import com.hnau.campus.entity.DormBed;
import com.hnau.campus.entity.DormBuilding;
import com.hnau.campus.entity.DormRoom;
import com.hnau.campus.excel.DormExportExcel;
import com.hnau.campus.excel.DormImportExcel;
import com.hnau.campus.mapper.DormBedMapper;
import com.hnau.campus.mapper.DormBuildingMapper;
import com.hnau.campus.mapper.DormRoomMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 宿舍资源 Excel 导入导出服务
 * <p>导入：模板 7 列，≤2MB、≤10000 行；逐行校验 + 文件内/入库重复检查，
 * 只要存在校验失败行则整批不写库并回显前 100 条错误；已存在床位 skipped。
 * 导出：全员床位（含空闲/停用）与当前有效分配结果，文本统一做公式注入转义。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DormExcelService {

    private static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final int MAX_ERROR_ROWS = 100;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final DormProperties properties;

    private final DormBuildingMapper buildingMapper;

    private final DormRoomMapper roomMapper;

    private final DormBedMapper bedMapper;

    private final PlatformTransactionManager transactionManager;

    // ------------------------------------------------------------------
    // 模板
    // ------------------------------------------------------------------

    public void writeTemplate(HttpServletResponse response) throws IOException {
        List<DormImportExcel> samples = new ArrayList<>();
        samples.add(sampleRow("1号楼", "男", "东区", "3", "301", "1", "靠窗"));
        samples.add(sampleRow("1号楼", "男", "东区", "3", "301", "2", "靠近门"));
        samples.add(sampleRow("1号楼", "男", "东区", "3", "301", "3", ""));
        samples.add(sampleRow("1号楼", "男", "东区", "3", "301", "4", ""));
        writeWorkbook(response, "宿舍资源导入模板", DormImportExcel.class, samples);
    }

    private DormImportExcel sampleRow(String buildingName, String gender, String area,
                                      String floorNo, String roomNo, String bedNo, String remark) {
        DormImportExcel row = new DormImportExcel();
        row.setBuildingName(buildingName);
        row.setGender(gender);
        row.setArea(area);
        row.setFloorNo(floorNo);
        row.setRoomNo(roomNo);
        row.setBedNo(bedNo);
        row.setRemark(remark);
        return row;
    }

    // ------------------------------------------------------------------
    // 导入
    // ------------------------------------------------------------------

    public Map<String, Object> importBeds(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException(40001, "请选择要导入的 Excel 文件");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BizException(40001, "仅支持 .xlsx 格式的 Excel 文件");
        }
        long maxBytes = (long) properties.getMaxImportFileMb() * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new BizException(40001, "导入文件不能超过 " + properties.getMaxImportFileMb() + "MB");
        }
        List<DormImportExcel> rows;
        try {
            rows = EasyExcel.read(file.getInputStream()).head(DormImportExcel.class).sheet().doReadSync();
        } catch (Exception e) {
            log.warn("宿舍资源导入文件解析失败：{}", e.getMessage());
            throw new BizException(40001, "文件解析失败，请使用系统提供的模板");
        }
        if (rows == null || rows.isEmpty()) {
            throw new BizException(40001, "文件内容为空");
        }
        if (rows.size() > properties.getMaxBedsPerImport()) {
            throw new BizException(40001, "单次导入不能超过 " + properties.getMaxBedsPerImport() + " 行");
        }

        // 系统已有数据（仅未删除）
        Map<String, DormBuilding> existingBuildings = new LinkedHashMap<>();
        for (DormBuilding b : buildingMapper.selectList(null)) {
            existingBuildings.put(b.getBuildingName(), b);
        }
        Map<String, DormRoom> existingRooms = new LinkedHashMap<>();
        for (DormRoom r : roomMapper.selectList(null)) {
            existingRooms.put(r.getBuildingId() + "#" + r.getRoomNo(), r);
        }
        Set<String> existingBedKeys = new HashSet<>();
        for (DormBed bd : bedMapper.selectList(null)) {
            existingBedKeys.add(bd.getRoomId() + "#" + bd.getBedNo());
        }

        List<String> errors = new ArrayList<>();
        Set<Integer> failedRowNos = new LinkedHashSet<>();
        List<ParsedRow> parsedRows = new ArrayList<>();
        Map<String, String> fileBuildingGenders = new HashMap<>();
        Map<String, Integer> fileRoomFloors = new HashMap<>();
        Set<String> fileBedKeys = new HashSet<>();

        for (int i = 0; i < rows.size(); i++) {
            int rowNo = i + 2;
            DormImportExcel row = rows.get(i);
            if (row == null) {
                continue;
            }
            List<String> rowErrors = new ArrayList<>();
            String buildingName = trimToNull(row.getBuildingName());
            if (buildingName == null) {
                rowErrors.add("楼栋名称不能为空");
            } else if (buildingName.length() > 50) {
                rowErrors.add("楼栋名称不能超过50个字符");
            }
            String genderRaw = trimToNull(row.getGender());
            String gender = DormQueryService.normalizeBuildingGender(genderRaw);
            if (genderRaw == null) {
                rowErrors.add("楼栋性别不能为空");
            } else if (gender == null) {
                rowErrors.add("楼栋性别只能为男/女/混");
            }
            String area = trimToNull(row.getArea());
            if (area != null && area.length() > 50) {
                rowErrors.add("区域不能超过50个字符");
            }
            Integer floorNo = parseFloor(row.getFloorNo());
            if (floorNo == null) {
                rowErrors.add("楼层必须为1~99的整数");
            }
            String roomNo = trimToNull(row.getRoomNo());
            if (roomNo == null) {
                rowErrors.add("房间号不能为空");
            } else if (roomNo.length() > 20) {
                rowErrors.add("房间号不能超过20个字符");
            }
            String bedNo = normalizeNumberText(trimToNull(row.getBedNo()));
            if (bedNo == null) {
                rowErrors.add("床位编号不能为空");
            } else if (bedNo.length() > 20) {
                rowErrors.add("床位编号不能超过20个字符");
            }
            String remark = trimToNull(row.getRemark());
            if (remark != null && remark.length() > 100) {
                rowErrors.add("备注不能超过100个字符");
            }

            // 文件内一致性 / 重复校验
            if (buildingName != null && gender != null) {
                String prev = fileBuildingGenders.putIfAbsent(buildingName, gender);
                if (prev != null && !prev.equals(gender)) {
                    rowErrors.add("同一楼栋「" + buildingName + "」的性别必须一致");
                }
            }
            if (buildingName != null && roomNo != null && floorNo != null) {
                String key = buildingName + "#" + roomNo;
                Integer prev = fileRoomFloors.putIfAbsent(key, floorNo);
                if (prev != null && !prev.equals(floorNo)) {
                    rowErrors.add("同一房间「" + roomNo + "」的楼层必须一致");
                }
            }
            if (buildingName != null && roomNo != null && bedNo != null) {
                String key = buildingName + "#" + roomNo + "#" + bedNo;
                if (!fileBedKeys.add(key)) {
                    rowErrors.add("文件内床位重复（" + buildingName + " " + roomNo + " " + bedNo + "）");
                }
            }

            // 与系统已有数据合并校验
            if (buildingName != null && gender != null) {
                DormBuilding existingBuilding = existingBuildings.get(buildingName);
                if (existingBuilding != null) {
                    if (!gender.equalsIgnoreCase(existingBuilding.getGender())) {
                        rowErrors.add("楼栋「" + buildingName + "」性别与系统已有数据不一致（已有："
                                + genderLabel(existingBuilding.getGender()) + "）");
                    }
                    if (roomNo != null && floorNo != null) {
                        DormRoom existingRoom = existingRooms.get(existingBuilding.getId() + "#" + roomNo);
                        if (existingRoom != null && !floorNo.equals(existingRoom.getFloorNo())) {
                            rowErrors.add("房间「" + roomNo + "」楼层与系统已有数据不一致（已有："
                                    + existingRoom.getFloorNo() + "层）");
                        }
                    }
                }
            }

            if (!rowErrors.isEmpty()) {
                failedRowNos.add(rowNo);
                for (String msg : rowErrors) {
                    if (errors.size() < MAX_ERROR_ROWS) {
                        errors.add("第" + rowNo + "行：" + msg);
                    }
                }
            } else {
                parsedRows.add(new ParsedRow(rowNo, buildingName, gender, area, floorNo, roomNo, bedNo, remark));
            }
        }

        if (!failedRowNos.isEmpty()) {
            return importResult(rows.size(), 0, 0, 0, 0, failedRowNos.size(), errors);
        }
        if (parsedRows.isEmpty()) {
            throw new BizException(40001, "文件内容为空");
        }

        int[] created = new int[3];
        int[] skipped = new int[1];
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            Map<String, Long> buildingIds = new HashMap<>();
            existingBuildings.forEach((name, b) -> buildingIds.put(name, b.getId()));
            Map<String, Long> roomIds = new HashMap<>();
            existingRooms.forEach((key, r) -> roomIds.put(key, r.getId()));
            Set<String> bedKeys = new HashSet<>(existingBedKeys);
            for (ParsedRow row : parsedRows) {
                Long buildingId = buildingIds.get(row.buildingName());
                if (buildingId == null) {
                    DormBuilding building = new DormBuilding();
                    building.setBuildingName(row.buildingName());
                    building.setGender(row.gender());
                    building.setArea(row.area());
                    building.setStatus(1);
                    buildingMapper.insert(building);
                    buildingId = building.getId();
                    buildingIds.put(row.buildingName(), buildingId);
                    created[0]++;
                }
                String roomKey = buildingId + "#" + row.roomNo();
                Long roomId = roomIds.get(roomKey);
                if (roomId == null) {
                    DormRoom room = new DormRoom();
                    room.setBuildingId(buildingId);
                    room.setFloorNo(row.floorNo());
                    room.setRoomNo(row.roomNo());
                    room.setRoomType("STANDARD");
                    room.setStatus(1);
                    roomMapper.insert(room);
                    roomId = room.getId();
                    roomIds.put(roomKey, roomId);
                    created[1]++;
                }
                String bedKey = roomId + "#" + row.bedNo();
                if (!bedKeys.add(bedKey)) {
                    skipped[0]++;
                    continue;
                }
                DormBed bed = new DormBed();
                bed.setRoomId(roomId);
                bed.setBedNo(row.bedNo());
                bed.setRemark(row.remark());
                bed.setStatus(0);
                bedMapper.insert(bed);
                created[2]++;
            }
        });
        log.info("宿舍资源导入完成：总行数={} 新建楼栋={} 新建房间={} 新建床位={} 跳过已存在={}",
                rows.size(), created[0], created[1], created[2], skipped[0]);
        return importResult(rows.size(), created[0], created[1], created[2], skipped[0], 0, errors);
    }

    private Map<String, Object> importResult(int total, int createdBuildings, int createdRooms,
                                              int createdBeds, int skippedBeds, int failedRows,
                                              List<String> errors) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("createdBuildings", createdBuildings);
        result.put("createdRooms", createdRooms);
        result.put("createdBeds", createdBeds);
        result.put("skippedBeds", skippedBeds);
        result.put("failedRows", failedRows);
        result.put("errors", errors);
        return result;
    }

    // ------------------------------------------------------------------
    // 导出
    // ------------------------------------------------------------------

    public void export(HttpServletResponse response, Long buildingId, Integer status) throws IOException {
        if (status != null && status != 0 && status != 1 && status != 2) {
            throw new BizException(40001, "床位状态不合法");
        }
        List<Map<String, Object>> records = bedMapper.selectExportRows(buildingId, status);
        List<DormExportExcel> rows = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            DormExportExcel row = new DormExportExcel();
            row.setBuildingName(safe(record.get("buildingName")));
            row.setGender(genderLabel(stringValue(record.get("gender"))));
            row.setFloorNo(stringValue(record.get("floorNo")));
            row.setRoomNo(safe(record.get("roomNo")));
            row.setBedNo(safe(record.get("bedNo")));
            row.setBedStatus(bedStatusLabel(record.get("bedStatus")));
            row.setStudentNo(safe(record.get("studentNo")));
            row.setRealName(safe(record.get("realName")));
            row.setClassName(safe(record.get("className")));
            row.setAssignedTime(stringValue(record.get("assignedTime")));
            row.setSessionName(safe(record.get("sessionName")));
            rows.add(row);
        }
        String fileName = "宿舍分配结果_" + LocalDate.now().format(DATE_FMT);
        writeWorkbook(response, fileName, DormExportExcel.class, rows);
    }

    private void writeWorkbook(HttpServletResponse response, String fileName,
                               Class<?> headClass, List<?> rows) throws IOException {
        response.setContentType(CONTENT_TYPE);
        response.setCharacterEncoding("UTF-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded + ".xlsx");
        EasyExcel.write(response.getOutputStream(), headClass).sheet("数据").doWrite(rows);
    }

    private static Integer parseFloor(String raw) {
        String value = normalizeNumberText(trimToNull(raw));
        if (value == null || !value.matches("\\d{1,2}")) {
            return null;
        }
        int floor = Integer.parseInt(value);
        return floor >= 1 && floor <= 99 ? floor : null;
    }

    /**
     * 处理 Excel 数字单元格被读成 "3.0" 的情况
     */
    private static String normalizeNumberText(String value) {
        if (value == null) {
            return null;
        }
        if (value.matches("^\\d+\\.0+$")) {
            return value.substring(0, value.indexOf('.'));
        }
        return value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String genderLabel(String gender) {
        if (gender == null) {
            return "";
        }
        return switch (gender.toUpperCase(Locale.ROOT)) {
            case "M" -> "男";
            case "F" -> "女";
            case "MIX" -> "混";
            default -> gender;
        };
    }

    private static String bedStatusLabel(Object status) {
        if (!(status instanceof Number n)) {
            return "";
        }
        return switch (n.intValue()) {
            case 0 -> "空闲";
            case 1 -> "已分配";
            case 2 -> "停用";
            default -> "";
        };
    }

    /**
     * 公式注入转义：文本以 = + - @ 或制表符/回车开头时前置单引号
     */
    private static String safe(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        if (text.isEmpty()) {
            return text;
        }
        char first = text.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + text;
        }
        return text;
    }

    private record ParsedRow(int rowNo, String buildingName, String gender, String area,
                             Integer floorNo, String roomNo, String bedNo, String remark) {
    }
}
