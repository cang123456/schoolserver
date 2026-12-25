package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hnau.campus.common.BizException;
import com.hnau.campus.entity.DormSession;
import com.hnau.campus.mapper.DormSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 选房开放时段服务
 * <p>状态由服务器时间实时推导：OPEN 进行中 / UPCOMING 未开始 / CLOSED 已结束 / NONE 无批次；
 * 管理端对停用批次返回 DISABLED。状态不落库，避免时间漂移。</p>
 */
@Service
@RequiredArgsConstructor
public class DormSessionService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DormSessionMapper sessionMapper;

    /**
     * 推导单个批次状态
     */
    public String statusOf(DormSession session, LocalDateTime now) {
        if (session == null) {
            return "NONE";
        }
        if (session.getEnabled() == null || session.getEnabled() != 1) {
            return "DISABLED";
        }
        if (now.isBefore(session.getStartTime())) {
            return "UPCOMING";
        }
        if (!now.isBefore(session.getEndTime())) {
            return "CLOSED";
        }
        return "OPEN";
    }

    /**
     * 当前生效批次视图（对外返回给 H5）
     */
    public Map<String, Object> activeView() {
        LocalDateTime now = LocalDateTime.now();
        List<DormSession> enabledList = sessionMapper.selectList(
                new LambdaQueryWrapper<DormSession>()
                        .eq(DormSession::getEnabled, 1)
                        .orderByAsc(DormSession::getStartTime));
        DormSession open = enabledList.stream()
                .filter(s -> "OPEN".equals(statusOf(s, now)))
                .findFirst().orElse(null);
        DormSession upcoming = enabledList.stream()
                .filter(s -> "UPCOMING".equals(statusOf(s, now)))
                .min(Comparator.comparing(DormSession::getStartTime))
                .orElse(null);
        DormSession closed = enabledList.stream()
                .filter(s -> "CLOSED".equals(statusOf(s, now)))
                .max(Comparator.comparing(DormSession::getEndTime))
                .orElse(null);
        DormSession chosen = open != null ? open : (upcoming != null ? upcoming : closed);

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("sessionId", chosen == null ? null : chosen.getId());
        view.put("sessionName", chosen == null ? null : chosen.getSessionName());
        view.put("status", statusOf(chosen, now));
        view.put("startTime", chosen == null ? null : chosen.getStartTime().format(FMT));
        view.put("endTime", chosen == null ? null : chosen.getEndTime().format(FMT));
        view.put("serverTime", now.format(FMT));
        return view;
    }

    /**
     * 选房前置校验：必须存在进行中的批次，否则抛 40901（附带状态与时间，便于前端提示）
     */
    public DormSession requireOpen() {
        Map<String, Object> view = activeView();
        String status = String.valueOf(view.get("status"));
        if (!"OPEN".equals(status)) {
            String msg = switch (status) {
                case "UPCOMING" -> "选房尚未开始";
                case "CLOSED" -> "选房已结束";
                default -> "当前没有开放的选房批次";
            };
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", status);
            data.put("startTime", view.get("startTime"));
            data.put("endTime", view.get("endTime"));
            data.put("serverTime", view.get("serverTime"));
            throw new BizException(40901, msg, data);
        }
        return sessionMapper.selectById((Long) view.get("sessionId"));
    }
}
