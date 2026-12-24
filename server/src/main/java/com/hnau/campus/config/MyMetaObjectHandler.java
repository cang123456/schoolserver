package com.hnau.campus.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.hnau.campus.common.UserContext;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充：插入时写入创建人/创建时间，更新时写入修改人/修改时间
 * <p>未登录场景（如定时任务、初始化数据）统一填充 0。</p>
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    private static final Long SYSTEM_USER_ID = 0L;

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        Long userId = currentUserId();
        strictInsertFill(metaObject, "createBy", Long.class, userId);
        strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updateBy", Long.class, userId);
        strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updateBy", Long.class, currentUserId());
        strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }

    /** 当前登录用户ID，取不到时视为系统操作 */
    private Long currentUserId() {
        Long userId = UserContext.userId();
        return userId == null ? SYSTEM_USER_ID : userId;
    }
}