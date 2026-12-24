package com.hnau.campus.controller;

import com.hnau.campus.ai.AiOrchestrator;
import com.hnau.campus.ai.AiProperties;
import com.hnau.campus.common.R;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.dto.AiAskDTO;
import com.hnau.campus.dto.AiChatDTO;
import com.hnau.campus.service.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI 助手接口
 * <p>/ai/ask 保持原有契约（answer + suggestions），仅追加 mode/model/degraded 等字段；
 * /ai/chat 支持 SSE 流式；未配置密钥或调用失败时自动降级规则引擎。</p>
 */
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    private final AiOrchestrator aiOrchestrator;

    private final AiProperties aiProperties;

    /** 提问（同步，兼容小程序与旧前端） */
    @PostMapping("/ask")
    public R<Map<String, Object>> ask(@RequestBody AiAskDTO dto) {
        return R.ok(aiOrchestrator.ask(UserContext.get(), dto == null ? null : dto.question(), null));
    }

    /** 推荐问题 */
    @GetMapping("/suggestions")
    public R<List<String>> suggestions() {
        return R.ok(aiService.suggestions());
    }

    /** 模型接入状态：供页面展示「模型/规则」徽标与运维探活 */
    @GetMapping("/status")
    public R<Map<String, Object>> status() {
        return R.ok(aiOrchestrator.status());
    }

    /** 对话：stream=true 返回 SSE（meta/delta/done/error），否则返回同步 JSON */
    @PostMapping(value = "/chat",
            produces = {MediaType.TEXT_EVENT_STREAM_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public Object chat(@RequestBody(required = false) AiChatDTO dto) {
        String question = dto == null ? null : dto.question();
        String conversationId = dto == null ? null : dto.conversationId();
        boolean stream = dto == null || dto.stream() == null ? aiProperties.isStream() : dto.stream();
        if (stream) {
            SseEmitter emitter = aiOrchestrator.stream(UserContext.get(), question, conversationId);
            return emitter;
        }
        return R.ok(aiOrchestrator.ask(UserContext.get(), question, conversationId));
    }
}