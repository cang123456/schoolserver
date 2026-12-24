package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.Message;
import com.hnau.campus.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内消息接口
 */
@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    /** 我的消息 */
    @GetMapping("/my")
    public R<List<Message>> my() {
        return R.ok(messageService.myMessages());
    }

    /** 我的消息分页（消息中心） */
    @GetMapping("/page")
    public R<IPage<Message>> page(@RequestParam(defaultValue = "1") long page,
                                  @RequestParam(defaultValue = "10") long size,
                                  @RequestParam(required = false) Integer isRead,
                                  @RequestParam(required = false) String type) {
        return R.ok(messageService.pageMyMessages(page, size, isRead, type));
    }

    /** 全部标记已读 */
    @PutMapping("/read-all")
    public R<Map<String, Object>> readAll() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("updated", messageService.markAllRead());
        return R.ok(data);
    }

    /** 标记已读 */
    @PutMapping("/{id}/read")
    public R<Void> read(@PathVariable Long id) {
        messageService.markRead(id);
        return R.ok();
    }

    /** 未读数量 */
    @GetMapping("/unread-count")
    public R<Map<String, Object>> unreadCount() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", messageService.unreadCount());
        return R.ok(data);
    }
}