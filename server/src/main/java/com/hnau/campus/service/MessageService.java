package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.common.BizException;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.Message;
import com.hnau.campus.mapper.MessageMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内消息业务
 */
@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> {

    /** 当前用户的消息列表 */
    public List<Message> myMessages() {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return list(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .orderByDesc(Message::getCreateTime)
                .orderByDesc(Message::getId));
    }

    /** 我的消息分页（消息中心），支持按已读状态与类型筛选 */
    public IPage<Message> pageMyMessages(long page, long size, Integer isRead, String type) {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        boolean hasType = type != null && !type.isBlank();
        return page(new Page<>(page, size), new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(isRead != null, Message::getIsRead, isRead)
                .eq(hasType, Message::getType, type)
                .orderByDesc(Message::getCreateTime)
                .orderByDesc(Message::getId));
    }

    /** 全部标记为已读 */
    public int markAllRead() {
        Long userId = UserContext.userId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        Message update = new Message();
        update.setIsRead(1);
        return baseMapper.update(update, new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0));
    }

    /** 标记为已读 */
    public void markRead(Long id) {
        Message message = getById(id);
        if (message == null) {
            throw new BizException("消息不存在");
        }
        if (!message.getUserId().equals(UserContext.userId())) {
            throw new BizException(403, "无权操作该消息");
        }
        message.setIsRead(1);
        updateById(message);
    }

    /**
     * 发送站内消息（服务端内部调用，不依赖登录上下文）
     *
     * @param userId  接收人ID
     * @param title   标题
     * @param content 内容
     * @param type    类型：SYSTEM/ATTENDANCE/WARNING/LEAVE
     */
    public void send(Long userId, String title, String content, String type) {
        if (userId == null) {
            return;
        }
        Message message = new Message();
        message.setUserId(userId);
        message.setTitle(title);
        message.setContent(content);
        message.setType(type == null || type.isBlank() ? "SYSTEM" : type);
        message.setIsRead(0);
        save(message);
    }

    /** 未读消息数 */
    public long unreadCount() {
        Long userId = UserContext.userId();
        if (userId == null) {
            return 0;
        }
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0));
        return count == null ? 0 : count;
    }
}