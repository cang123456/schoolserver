package com.hnau.campus.face;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 通过 HTTP 调用 Python 人脸服务
 * <p>不自动重试（避免放大超时）；连续失败达到阈值后熔断，熔断期间直接抛 unreachable，
 * 由业务层决定降级还是拒绝打卡。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HttpFaceClient implements FaceClient {

    private final FaceProperties props;
    private final ObjectMapper objectMapper;

    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private volatile long openUntil = 0L;
    private volatile FaceModels.Health cachedHealth;
    private volatile long healthCheckedAt = 0L;
    private volatile String lastError = "";

    private RestClient client;

    private synchronized RestClient client() {
        if (client == null) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(props.getConnectTimeoutMs());
            factory.setReadTimeout(props.getReadTimeoutMs());
            client = RestClient.builder()
                    .baseUrl(props.getServiceUrl())
                    .requestFactory(factory)
                    .build();
        }
        return client;
    }

    @Override
    public FaceModels.Health health() {
        long now = System.currentTimeMillis();
        if (cachedHealth != null && now - healthCheckedAt < 5000) {
            return cachedHealth;
        }
        try {
            String raw = client().get().uri("/healthz").retrieve().body(String.class);
            JsonNode root = objectMapper.readTree(raw);
            boolean ready = "ok".equalsIgnoreCase(root.path("status").asText());
            cachedHealth = new FaceModels.Health(
                    root.path("status").asText("degraded"),
                    root.path("version").asText("-"),
                    root.path("device").asText("cpu"),
                    root.path("provider").asText("-"),
                    ready);
            if (ready) {
                lastError = "";
            }
        } catch (Exception e) {
            cachedHealth = new FaceModels.Health("down", "-", "-", "-", false);
            lastError = "人脸服务不可达";
        }
        healthCheckedAt = now;
        return cachedHealth;
    }

    @Override
    public FaceModels.EmbedResult embed(String image) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("image", image);
        JsonNode data = post("/v1/embed", body);
        return new FaceModels.EmbedResult(
                toArray(data.path("feature")),
                data.path("quality").asDouble(),
                data.path("dim").asInt(props.getFeatureDim()),
                data.path("latencyMs").asInt());
    }

    @Override
    public FaceModels.EnrollResult enroll(List<String> images) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("images", images);
        JsonNode data = post("/v1/enroll", body);
        List<Double> pairs = new ArrayList<>();
        for (JsonNode node : data.path("pairScores")) {
            pairs.add(node.asDouble());
        }
        return new FaceModels.EnrollResult(
                toArray(data.path("feature")),
                data.path("quality").asDouble(),
                data.path("templCount").asInt(1),
                pairs,
                data.path("latencyMs").asInt());
    }

    @Override
    public FaceModels.VerifyResult verify(double[] referenceFeature, String probeImage, List<String> frames,
                                          boolean liveness, double threshold) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("probe_image", probeImage);
        body.put("reference_feature", referenceFeature);
        body.put("threshold", threshold);
        body.put("need_liveness", liveness);
        if (frames != null && !frames.isEmpty()) {
            body.put("frames", frames);
        }
        JsonNode data = post("/v1/verify", body);
        return new FaceModels.VerifyResult(
                data.path("passed").asBoolean(false),
                data.path("score").asDouble(),
                data.path("threshold").asDouble(threshold),
                data.path("liveness").asText("skipped"),
                data.path("reason").isNull() ? null : data.path("reason").asText(null),
                data.path("quality").asDouble(),
                data.path("latencyMs").asInt());
    }

    @Override
    public String lastError() {
        return lastError;
    }

    /** 统一 POST：解析 {code,message,data}，code!=0 抛业务异常 */
    private JsonNode post(String path, Object body) {
        if (System.currentTimeMillis() < openUntil) {
            throw new FaceServiceException("unreachable", "人脸服务已熔断，请稍后重试");
        }
        String raw;
        try {
            raw = client().post()
                    .uri(path)
                    .header("X-Face-Token", props.getToken() == null ? "" : props.getToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            trip(e);
            throw new FaceServiceException("unreachable", "人脸服务不可用");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(raw);
        } catch (IOException e) {
            trip(e);
            throw new FaceServiceException("bad-response", "人脸服务返回格式异常");
        }

        int code = root.path("code").asInt(-1);
        consecutiveFailures.set(0);
        if (code != 0) {
            String shortCode = root.path("message").asText("");
            throw new FaceServiceException(translateReason(shortCode), translate(shortCode));
        }
        return root.path("data");
    }

    private void trip(Exception error) {
        lastError = "人脸服务不可达";
        int failures = consecutiveFailures.incrementAndGet();
        log.warn("人脸服务调用失败（连续 {} 次）：{}", failures, error.getMessage());
        if (failures >= props.getBreakerFailures()) {
            openUntil = System.currentTimeMillis() + props.getBreakerSeconds() * 1000L;
            consecutiveFailures.set(0);
            log.warn("人脸服务熔断 {} 秒", props.getBreakerSeconds());
        }
    }

    private String translateReason(String shortCode) {
        return switch (shortCode) {
            case "no_face" -> "no-face";
            case "multi_face" -> "multi-face";
            case "low_quality" -> "low-quality";
            case "bad_image" -> "bad-image";
            case "liveness_failed" -> "liveness";
            case "model_not_loaded" -> "not-ready";
            case "bad_request" -> "bad-request";
            case "mismatch" -> "mismatch";
            default -> "bad-response";
        };
    }

    private String translate(String shortCode) {
        return switch (shortCode) {
            case "no_face" -> "未检测到人脸，请正对摄像头";
            case "multi_face" -> "画面中有多张人脸，请单人核验";
            case "low_quality" -> "人脸质量不足，请靠近并保持光线均匀";
            case "bad_image" -> "图片解析失败，请重新采集";
            case "liveness_failed" -> "活体检测未通过，请使用真人摄像头";
            case "model_not_loaded" -> "人脸服务模型未就绪";
            case "bad_request" -> "人脸请求参数不完整";
            case "mismatch" -> "人脸与底照不匹配，请重试";
            default -> "人脸服务返回异常";
        };
    }

    private double[] toArray(JsonNode node) {
        if (node == null || !node.isArray() || node.isEmpty()) {
            throw new FaceServiceException("bad-response", "人脸服务未返回特征");
        }
        double[] values = new double[node.size()];
        for (int i = 0; i < node.size(); i++) {
            values[i] = node.get(i).asDouble();
        }
        return values;
    }
}