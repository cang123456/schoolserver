package com.hnau.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hnau.campus.common.BusinessType;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.entity.Notice;
import com.hnau.campus.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 通知公告接口
 */
@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    /** 公告分页 */
    @GetMapping
    public R<IPage<Notice>> page(@RequestParam(defaultValue = "1") long page,
                                 @RequestParam(defaultValue = "10") long size,
                                 @RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String type) {
        return R.ok(noticeService.pageNotices(page, size, keyword, type));
    }

    /** 最新公告 */
    @GetMapping("/latest")
    public R<List<Notice>> latest(@RequestParam(defaultValue = "5") Integer limit) {
        return R.ok(noticeService.latestNotices(limit == null ? 5 : limit));
    }

    /** 新增公告 */
    @OperLog(title = "通知公告", type = BusinessType.INSERT)
    @PostMapping
    public R<Void> save(@RequestBody Notice notice) {
        noticeService.saveNotice(notice);
        return R.ok();
    }

    /** 修改公告 */
    @OperLog(title = "通知公告", type = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Notice notice) {
        noticeService.updateNotice(id, notice);
        return R.ok();
    }

    /** 删除公告 */
    @OperLog(title = "通知公告", type = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        noticeService.deleteNotice(id);
        return R.ok();
    }
}