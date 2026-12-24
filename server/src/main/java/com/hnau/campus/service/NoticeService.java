package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.Notice;
import com.hnau.campus.mapper.NoticeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知公告业务
 */
@Service
public class NoticeService extends ServiceImpl<NoticeMapper, Notice> {

    /** 公告分页 */
    public IPage<Notice> pageNotices(long page, long size, String keyword, String type) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .eq(type != null && !type.isBlank(), Notice::getType, type)
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Notice::getTitle, keyword)
                    .or().like(Notice::getType, keyword)
                    .or().like(Notice::getPublisher, keyword));
        }
        return page(new Page<>(page, size), wrapper);
    }

    /** 最新公告 */
    public List<Notice> latestNotices(int limit) {
        return list(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getStatus, 1)
                .orderByDesc(Notice::getPublishTime)
                .last("LIMIT " + Math.max(1, limit)));
    }

    /** 新增公告 */
    public void saveNotice(Notice notice) {
        notice.setId(null);
        if (notice.getStatus() == null) {
            notice.setStatus(1);
        }
        if (notice.getPublishTime() == null) {
            notice.setPublishTime(LocalDateTime.now());
        }
        if (notice.getPublisher() == null || notice.getPublisher().isBlank()) {
            var user = UserContext.get();
            notice.setPublisher(user == null ? "系统管理员" : user.realName());
        }
        save(notice);
    }

    /** 修改公告 */
    public void updateNotice(Long id, Notice notice) {
        if (getById(id) == null) {
            throw new BizException("公告不存在");
        }
        notice.setId(id);
        updateById(notice);
    }

    /** 删除公告 */
    public void deleteNotice(Long id) {
        if (getById(id) == null) {
            throw new BizException("公告不存在");
        }
        removeById(id);
    }
}