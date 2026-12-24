package com.hnau.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hnau.campus.entity.SysOperLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志 Mapper
 */
@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
}