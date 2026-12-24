package com.hnau.campus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hnau.campus.entity.SysOperLog;
import com.hnau.campus.mapper.SysOperLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 操作日志：异步落库 + 后台分页查询
 */
@Slf4j
@Service
public class OperLogService extends ServiceImpl<SysOperLogMapper, SysOperLog> {

    /** 异步写入，失败不影响业务主流程 */
    @Async("logExecutor")
    public void saveAsync(SysOperLog operLog) {
        try {
            save(operLog);
        } catch (Exception e) {
            log.warn("记录操作日志失败：{}", e.getMessage());
        }
    }

    /** 操作日志分页：支持标题、操作人、状态、业务类型过滤 */
    public IPage<SysOperLog> page(long page, long size, String title, String operName,
                                  Integer status, String businessType) {
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<SysOperLog>()
                .like(title != null && !title.isBlank(), SysOperLog::getTitle, title)
                .like(operName != null && !operName.isBlank(), SysOperLog::getOperName, operName)
                .eq(status != null, SysOperLog::getStatus, status)
                .eq(businessType != null && !businessType.isBlank(), SysOperLog::getBusinessType, businessType)
                .orderByDesc(SysOperLog::getId);
        return baseMapper.selectPage(new Page<>(page, size), wrapper);
    }

    /** 当天日志条数（用于工作台展示系统活跃度） */
    public long todayCount() {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysOperLog>()
                .ge(SysOperLog::getCreateTime, LocalDate.now().atStartOfDay()));
        return count == null ? 0 : count;
    }
}