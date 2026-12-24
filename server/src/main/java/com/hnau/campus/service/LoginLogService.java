package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.entity.SysLoginLog;
import com.hnau.campus.mapper.SysLoginLogMapper;
import com.hnau.campus.util.ClientUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 登录日志：登录成功与失败均记录，写库失败不影响主流程
 */
@Slf4j
@Service
public class LoginLogService extends ServiceImpl<SysLoginLogMapper, SysLoginLog> {

    /**
     * 记录一次登录尝试
     *
     * @param username 登录账号
     * @param success  是否成功
     * @param msg      提示信息
     */
    public void record(String username, boolean success, String msg) {
        try {
            HttpServletRequest request = ClientUtils.currentRequest();
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setUsername(username);
            loginLog.setStatus(success ? 1 : 0);
            loginLog.setMsg(truncate(msg, 255));
            loginLog.setIp(ClientUtils.clientIp(request));
            loginLog.setBrowser(ClientUtils.userAgent(request));
            loginLog.setLoginTime(LocalDateTime.now());
            save(loginLog);
        } catch (Exception e) {
            log.warn("记录登录日志失败：{}", e.getMessage());
        }
    }

    /** 登录日志分页 */
    public IPage<SysLoginLog> page(long page, long size, String username, Integer status) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<SysLoginLog>()
                .like(username != null && !username.isBlank(), SysLoginLog::getUsername, username)
                .eq(status != null, SysLoginLog::getStatus, status)
                .orderByDesc(SysLoginLog::getId);
        return baseMapper.selectPage(new Page<>(page, size), wrapper);
    }

    private String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}