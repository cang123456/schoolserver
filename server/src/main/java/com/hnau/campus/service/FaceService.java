package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.FaceEnrollDTO;
import com.hnau.campus.dto.FaceVerifyDTO;
import com.hnau.campus.entity.Attendance;
import com.hnau.campus.entity.FaceProfile;
import com.hnau.campus.entity.FaceVerifyLog;
import com.hnau.campus.face.FaceCheckOutcome;
import com.hnau.campus.face.FaceClient;
import com.hnau.campus.face.FaceModels;
import com.hnau.campus.face.FaceProperties;
import com.hnau.campus.face.FaceServiceException;
import com.hnau.campus.mapper.AttendanceMapper;
import com.hnau.campus.mapper.FaceProfileMapper;
import com.hnau.campus.mapper.FaceVerifyLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 人脸业务：注册、核验、打卡融合、失败限次与照片留存
 * <p>特征计算全部在独立 Python 服务完成，本类只做鉴权、落库、降级判定与留痕，
 * 因此 Java 侧不需要任何图像处理依赖。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FaceService {

    /** 特征模型标识，与 Python 侧下载的 w600k_mbf 一致 */
    private static final String MODEL = "w600k_mbf";

    /** 单张图片上限，超过 10MB 的底照本身质量也可疑 */
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;

    /** 采样间隔内允许的最大尝试次数窗口，key 为用户ID，value 为失败时间戳 */
    private final Map<Long, Deque<Long>> failures = new ConcurrentHashMap<>();

    private final FaceProperties props;
    private final FaceClient client;
    private final FaceProfileMapper profileMapper;
    private final FaceVerifyLogMapper logMapper;
    private final AttendanceMapper attendanceMapper;
    private final ObjectMapper objectMapper;

    @Value("${campus.upload.path:./uploads}")
    private String uploadPath;

    // ---------------------------------------------------------------- 状态

    /** 人脸状态：开关、服务可达性、是否已录入、剩余重试次数 */
    public Map<String, Object> status() {
        LoginUser user = UserContext.get();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enabled", props.isEnabled());
        data.put("provider", props.getProvider());
        data.put("mode", props.getMode());
        data.put("model", MODEL);
        data.put("threshold", props.getThreshold());
        data.put("liveness", props.getLiveness());
        data.put("maxRetry", props.getMaxRetry());
        if (!props.isEnabled()) {
            data.put("serviceReachable", false);
            data.put("enrolled", false);
            data.put("remainingRetry", props.getMaxRetry());
            data.put("locked", false);
            return data;
        }

        FaceModels.Health health = client.health();
        data.put("serviceReachable", health.ready());
        data.put("serviceStatus", health.status());
        data.put("serviceVersion", health.version());
        data.put("device", health.device());
        if (!health.ready()) {
            data.put("lastError", client.lastError());
        }
        boolean enrolled = user != null && profile(user.id()) != null;
        data.put("enrolled", enrolled);
        data.put("remainingRetry", user == null ? props.getMaxRetry() : remainingRetry(user.id()));
        data.put("locked", user != null && locked(user.id()));
        return data;
    }

    // ---------------------------------------------------------------- 注册

    /** 学生录入底照：多帧取双模板，旧底照原地更新，重录即生效 */
    public Map<String, Object> enroll(FaceEnrollDTO dto) {
        LoginUser user = requireUser();
        requireEnabled();
        if (dto == null || dto.imageUrls() == null || dto.imageUrls().isEmpty()) {
            throw new BizException("请先采集人脸照片");
        }
        if (dto.imageUrls().size() > 3) {
            throw new BizException("人脸照片最多 3 张");
        }
        List<String> images = new ArrayList<>();
        for (String url : dto.imageUrls()) {
            images.add(toBase64(url));
        }

        FaceModels.EnrollResult result;
        try {
            result = client.enroll(images);
        } catch (FaceServiceException e) {
            writeLog(user.id(), "enroll", null, props.getThreshold(), false, "skipped", e.reason(), null);
            throw new BizException(e.getMessage());
        }

        FaceProfile profile = profile(user.id());
        boolean exists = profile != null;
        if (!exists) {
            profile = new FaceProfile();
            profile.setUserId(user.id());
        }
        profile.setImageUrl(isBlank(dto.imageUrl()) ? dto.imageUrls().get(0) : dto.imageUrl().trim());
        profile.setFeature(writeFeature(result.feature()));
        profile.setQuality(result.quality());
        profile.setTemplCount(result.templCount());
        profile.setProvider(MODEL);
        profile.setThresholdOverride(dto.thresholdOverride());
        profile.setStatus(1);
        if (exists) {
            profileMapper.updateById(profile);
        } else {
            profileMapper.insert(profile);
        }
        clearFailures(user.id());
        writeLog(user.id(), "enroll", maxPairScore(result.pairScores()), props.getThreshold(), true,
                "skipped", null, result.latencyMs());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("quality", result.quality());
        data.put("templCount", result.templCount());
        data.put("threshold", thresholdOf(profile));
        data.put("imageUrl", profile.getImageUrl());
        return data;
    }

    // ---------------------------------------------------------------- 核验

    /** 主动核验：不通过也返回 200，便于前端展示分数与剩余次数 */
    public Map<String, Object> verify(FaceVerifyDTO dto) {
        LoginUser user = requireUser();
        requireEnabled();
        if (dto == null || isBlank(dto.imageUrl())) {
            throw new BizException("请提交待核验的人脸照片");
        }
        FaceProfile profile = requireProfile(user.id());
        assertNotLocked(user.id());

        FaceModels.VerifyResult result;
        try {
            result = compare(profile, dto);
        } catch (FaceServiceException e) {
            throw new BizException(e.getMessage());
        }

        if (result.passed()) {
            clearFailures(user.id());
        } else {
            markFailure(user.id());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("passed", result.passed());
        data.put("score", scorePercent(result.score()));
        data.put("threshold", result.threshold());
        data.put("liveness", result.liveness());
        data.put("remainingRetry", remainingRetry(user.id()));
        if (!result.passed()) {
            data.put("reason", result.reason());
            data.put("message", reasonMessage(result.reason()));
        }
        return data;
    }

    /**
     * 打卡时的人脸判定，按 4.3 降级矩阵返回结论
     * <p>缺图与未录入直接 400（避免静默绕过）；服务不可用或比对不通过时，
     * required 模式 400 不写库，optional 模式降级写库并标记。</p>
     */
    public FaceCheckOutcome verifyForCheck(Long userId, FaceVerifyDTO dto) {
        if (!props.isEnabled()) {
            return FaceCheckOutcome.disabled();
        }
        if (dto == null || isBlank(dto.imageUrl())) {
            throw new BizException("请先完成人脸核验");
        }
        FaceProfile profile = profile(userId);
        if (profile == null) {
            throw new BizException("暂无人脸底照，请先完成人脸录入");
        }
        assertNotLocked(userId);

        FaceModels.VerifyResult result;
        try {
            result = compare(profile, dto);
        } catch (FaceServiceException e) {
            String message = "人脸服务暂不可用，已按定位打卡记录";
            if (props.required()) {
                throw new BizException("人脸服务暂不可用，请稍后再试");
            }
            return new FaceCheckOutcome(true, true, false, true, null, e.reason(), message);
        }

        if (result.passed()) {
            clearFailures(userId);
            return new FaceCheckOutcome(true, true, true, false, result.score(), null, null);
        }
        int remaining = markFailure(userId);
        String message = reasonMessage(result.reason());
        if (props.required()) {
            throw new BizException(message + "（今日还可尝试 " + remaining + " 次）");
        }
        return new FaceCheckOutcome(true, true, false, true, result.score(), result.reason(), message);
    }

    // ---------------------------------------------------------------- 照片留存

    /** 清理超过留存期的打卡照片，返回清理条数 */
    public int cleanExpiredPhotos() {
        if (!props.isEnabled()) {
            return 0;
        }
        LocalDate cutoff = LocalDate.now().minusDays(Math.max(props.getPhotoRetentionDays(), 1));
        List<Attendance> records = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                .lt(Attendance::getAttendDate, cutoff)
                .isNotNull(Attendance::getPhotoUrl)
                .ne(Attendance::getPhotoUrl, ""));
        int cleaned = 0;
        for (Attendance record : records) {
            deleteQuietly(record.getPhotoUrl());
            attendanceMapper.update(new Attendance(), new LambdaUpdateWrapper<Attendance>()
                    .eq(Attendance::getId, record.getId())
                    .set(Attendance::getPhotoUrl, null));
            cleaned++;
        }
        if (cleaned > 0) {
            log.info("清理过期人脸打卡照片 {} 条", cleaned);
        }
        return cleaned;
    }

    // ---------------------------------------------------------------- 内部实现

    /** 一次完整比对：读特征 → 图片转 base64 → 调服务 → 写核验日志 */
    private FaceModels.VerifyResult compare(FaceProfile profile, FaceVerifyDTO dto) {
        double threshold = thresholdOf(profile);
        List<String> frames = new ArrayList<>();
        if (dto.livenessFrames() != null) {
            for (String frame : dto.livenessFrames()) {
                if (!isBlank(frame)) {
                    frames.add(toBase64(frame));
                }
            }
        }
        boolean needLiveness = dto.needLiveness() == null ? props.livenessEnabled() : dto.needLiveness();
        // L1 至少 3 帧才能算帧间位移，不足时退化为纯比对而不是直接判失败
        needLiveness = needLiveness && frames.size() >= 3;
        try {
            FaceModels.VerifyResult result = client.verify(readFeature(profile), toBase64(dto.imageUrl()), frames,
                    needLiveness, threshold);
            writeLog(profile.getUserId(), "check", result.score(), result.threshold(), result.passed(),
                    result.liveness(), result.reason(), result.latencyMs());
            return result;
        } catch (FaceServiceException e) {
            writeLog(profile.getUserId(), "check", null, threshold, false, "skipped", e.reason(), null);
            throw e;
        }
    }

    /** 当前用户的底照，未录入返回 null */
    private FaceProfile profile(Long userId) {
        return profileMapper.selectOne(new LambdaQueryWrapper<FaceProfile>()
                .eq(FaceProfile::getUserId, userId)
                .eq(FaceProfile::getStatus, 1)
                .last("LIMIT 1"));
    }

    private FaceProfile requireProfile(Long userId) {
        FaceProfile profile = profile(userId);
        if (profile == null) {
            throw new BizException("暂无人脸底照，请先完成人脸录入");
        }
        return profile;
    }

    private double thresholdOf(FaceProfile profile) {
        return profile.getThresholdOverride() == null ? props.getThreshold() : profile.getThresholdOverride();
    }

    /** 本地图片地址转 base64，只允许 /files/ 下的上传目录，避免路径穿越 */
    private String toBase64(String url) {
        if (isBlank(url)) {
            throw new BizException("人脸图片地址为空");
        }
        String trimmed = url.trim();
        if (!trimmed.startsWith("/files/")) {
            throw new BizException("人脸图片地址不合法");
        }
        Path root = Paths.get(uploadPath).toAbsolutePath().normalize();
        Path target = root.resolve(trimmed.substring("/files/".length())).normalize();
        if (!target.startsWith(root)) {
            throw new BizException("人脸图片地址不合法");
        }
        try {
            if (Files.size(target) > MAX_IMAGE_BYTES) {
                throw new BizException("人脸图片过大，请重新采集");
            }
            return Base64.getEncoder().encodeToString(Files.readAllBytes(target));
        } catch (IOException e) {
            throw new BizException("人脸图片读取失败，请重新采集");
        }
    }

    private String writeFeature(double[] feature) {
        try {
            return objectMapper.writeValueAsString(feature);
        } catch (Exception e) {
            throw new BizException("人脸特征保存失败");
        }
    }

    private double[] readFeature(FaceProfile profile) {
        try {
            return objectMapper.readValue(profile.getFeature(), double[].class);
        } catch (Exception e) {
            throw new BizException("人脸底照已损坏，请重新录入");
        }
    }

    /** 核验日志留痕，写库失败不影响主流程 */
    private void writeLog(Long userId, String scene, Double score, double threshold, boolean passed,
                          String liveness, String reason, Integer latencyMs) {
        try {
            FaceVerifyLog entry = new FaceVerifyLog();
            entry.setUserId(userId);
            entry.setScene(scene);
            entry.setScore(score);
            entry.setThreshold(threshold);
            entry.setPassed(passed ? 1 : 0);
            entry.setLiveness(liveness);
            entry.setReason(reason);
            entry.setLatencyMs(latencyMs);
            logMapper.insert(entry);
        } catch (Exception e) {
            log.warn("人脸核验日志写入失败：{}", e.getMessage());
        }
    }

    private LoginUser requireUser() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    private void requireEnabled() {
        if (!props.isEnabled()) {
            throw new BizException("人脸功能未启用");
        }
    }

    private void assertNotLocked(Long userId) {
        if (locked(userId)) {
            throw new BizException("人脸核验失败次数过多，请 " + props.getLockMinutes() + " 分钟后再试");
        }
    }

    /** 失败时间窗口，锁定分钟数之前的记录自动失效 */
    private Deque<Long> window(Long userId) {
        Deque<Long> deque = failures.computeIfAbsent(userId, key -> new ArrayDeque<>());
        long deadline = System.currentTimeMillis() - Math.max(props.getLockMinutes(), 1) * 60_000L;
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < deadline) {
                deque.pollFirst();
            }
        }
        return deque;
    }

    private int markFailure(Long userId) {
        Deque<Long> deque = window(userId);
        synchronized (deque) {
            deque.addLast(System.currentTimeMillis());
        }
        return remainingRetry(userId);
    }

    private int remainingRetry(Long userId) {
        Deque<Long> deque = window(userId);
        synchronized (deque) {
            return Math.max(0, props.getMaxRetry() - deque.size());
        }
    }

    private boolean locked(Long userId) {
        return remainingRetry(userId) <= 0;
    }

    private void clearFailures(Long userId) {
        failures.remove(userId);
    }

    private void deleteQuietly(String url) {
        if (isBlank(url) || !url.startsWith("/files/")) {
            return;
        }
        Path root = Paths.get(uploadPath).toAbsolutePath().normalize();
        Path target = root.resolve(url.trim().substring("/files/".length())).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("打卡照片删除失败：{}", e.getMessage());
        }
    }

    private Double maxPairScore(List<Double> scores) {
        if (scores == null || scores.isEmpty()) {
            return null;
        }
        return scores.stream().mapToDouble(Double::doubleValue).max().orElse(0D);
    }

    /** 相似度转百分制，前端按 >85 / 70-85 / <70 着色；负相似度按 0 计 */
    private double scorePercent(double score) {
        double clamped = Math.max(0.0, Math.min(1.0, score));
        return Math.round(clamped * 10_000) / 100.0;
    }

    private String reasonMessage(String reason) {
        if (reason == null) {
            return "人脸核验未通过，请重试";
        }
        return switch (reason) {
            case "liveness", "liveness_failed" -> "活体检测未通过，请使用真人摄像头";
            case "multi-face", "multi_face" -> "画面中有多张人脸，请单人核验";
            case "no-face", "no_face" -> "未检测到人脸，请正对摄像头";
            case "low-quality", "low_quality" -> "人脸质量不足，请靠近并保持光线均匀";
            case "bad-image", "bad_image" -> "图片解析失败，请重新采集";
            case "unreachable", "timeout", "not-ready", "bad-response" -> "人脸服务暂不可用，请稍后再试";
            default -> "人脸与底照不匹配，请重试";
        };
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}