package com.hnau.campus.service;

import com.hnau.campus.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传业务：按日期分目录存放，返回可直接访问的相对地址
 */
@Service
public class FileService {

    /** 允许上传的扩展名（图片 + 常用文档） */
    private static final Set<String> ALLOWED_EXT =
            Set.of("jpg", "jpeg", "png", "gif", "webp", "pdf", "doc", "docx", "xls", "xlsx");

    /** 单文件上限 10MB，与 application.yml 的 multipart 配置保持一致 */
    private static final long MAX_SIZE = 10L * 1024 * 1024;

    @Value("${campus.upload.path:./uploads}")
    private String uploadPath;

    /**
     * 保存上传文件
     *
     * @param file 表单文件
     * @return url（相对 context-path，可直接用于 &lt;img src&gt;）、name（原始文件名）、size（字节）
     */
    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("文件大小不能超过 10MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().trim();
        String ext = extension(original);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("不支持的文件类型：" + (ext.isEmpty() ? "未知" : ext));
        }
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(fileName).toFile());
        } catch (IOException e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", "/files/" + datePath + "/" + fileName);
        data.put("name", original.isEmpty() ? fileName : original);
        data.put("size", file.getSize());
        return data;
    }

    /** 上传根目录的绝对路径（静态资源映射使用），不存在时自动创建 */
    public Path rootPath() {
        Path root = Paths.get(uploadPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new BizException("上传目录不可用：" + e.getMessage());
        }
        return root;
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase();
    }
}