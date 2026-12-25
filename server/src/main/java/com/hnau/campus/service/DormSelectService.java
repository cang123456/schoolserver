package com.hnau.campus.service;

import com.hnau.campus.common.BizException;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.DormAssignment;
import com.hnau.campus.entity.DormSession;
import com.hnau.campus.mapper.DormAssignmentMapper;
import com.hnau.campus.mapper.DormBedMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 选房核心服务（并发防超卖 + 一人一床）
 * <p>事务内统一按「先 INSERT 有效分配 → 再条件 UPDATE 床位」顺序执行：
 * 分配表生成列唯一约束防一人多床/一床多人，床位条件更新防超卖，任一失败整体回滚。
 * 死锁/锁等待异常新事务重试不超过 2 次。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DormSelectService {

    private static final int MAX_ATTEMPTS = 3;

    private final DormAssignmentMapper assignmentMapper;

    private final DormBedMapper bedMapper;

    private final DormQueryService queryService;

    private final DormSessionService sessionService;

    private final DormRateLimiter rateLimiter;

    private final PlatformTransactionManager transactionManager;

    /**
     * 提交选房
     */
    public Map<String, Object> select(Long bedId) {
        LoginUser user = requireStudent();
        // ① 限流（单次/秒、每分钟上限）
        rateLimiter.checkSelect(user.id());
        // ② 开放时段校验（服务器时间）
        DormSession session = sessionService.requireOpen();
        if (bedId == null) {
            throw new BizException(40001, "请选择床位");
        }
        // ③ 已有有效分配：同床幂等，异床拒绝
        DormAssignment existing = assignmentMapper.selectActiveByStudent(user.id());
        if (existing != null) {
            if (bedId.equals(existing.getBedId())) {
                return detail(existing.getId());
            }
            throw new BizException(40902, "你已选过宿舍，如需更换请联系管理员释放后再选");
        }
        // ④ 服务端反查床位/房间/楼栋并校验启用与性别
        DormQueryService.BedRef bedRef = queryService.requireSelectableBed(bedId, user);

        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            DormQueryService.BedRef currentBed = bedRef;
            try {
                return tx.execute(status -> doSelect(user, session, currentBed));
            } catch (BizException e) {
                throw e;
            } catch (DataAccessException e) {
                if (!isDeadlock(e)) {
                    log.error("选房写库失败 studentId={} bedId={}", user.id(), bedId, e);
                    throw new BizException(500, "系统繁忙，请稍后重试");
                }
                log.warn("选房遇到锁冲突，第 {} 次重试 studentId={} bedId={}", attempt, user.id(), bedId);
                if (attempt >= MAX_ATTEMPTS) {
                    throw new BizException(500, "系统繁忙，请稍后重试");
                }
                sleepQuietly(30L * attempt);
                // 重试前重新判定：可能已被其他请求选走，或本学生已成功
                DormAssignment again = assignmentMapper.selectActiveByStudent(user.id());
                if (again != null) {
                    if (bedId.equals(again.getBedId())) {
                        return detail(again.getId());
                    }
                    throw new BizException(40902, "你已选过宿舍，如需更换请联系管理员释放后再选");
                }
                bedRef = queryService.requireSelectableBed(bedId, user);
            }
        }
        throw new BizException(500, "系统繁忙，请稍后重试");
    }

    /**
     * 事务内选房：INSERT 分配 → 条件 UPDATE 床位（影响 0 行抛 40903 回滚）
     */
    private Map<String, Object> doSelect(LoginUser user, DormSession session, DormQueryService.BedRef bedRef) {
        DormAssignment assignment = new DormAssignment();
        assignment.setSessionId(session.getId());
        assignment.setStudentId(user.id());
        assignment.setBuildingId(bedRef.buildingId());
        assignment.setRoomId(bedRef.roomId());
        assignment.setBedId(bedRef.bedId());
        assignment.setStatus(0);
        assignment.setAssignedTime(LocalDateTime.now());
        try {
            assignmentMapper.insert(assignment);
        } catch (DuplicateKeyException e) {
            // 唯一约束冲突：再判是本人并发（同床幂等/异床 40902）还是床位被他人抢占
            DormAssignment again = assignmentMapper.selectActiveByStudent(user.id());
            if (again != null) {
                if (bedRef.bedId().equals(again.getBedId())) {
                    return detail(again.getId());
                }
                throw new BizException(40902, "你已选过宿舍，如需更换请联系管理员释放后再选");
            }
            throw new BizException(40903, "手慢了，该床位已被其他同学选走");
        }
        int rows = bedMapper.markAssigned(bedRef.bedId(), user.id());
        if (rows != 1) {
            // 抛出运行时异常触发事务回滚，已插入的分配记录一并撤销
            throw new BizException(40903, "手慢了，该床位已被其他同学选走");
        }
        return detail(assignment.getId());
    }

    /**
     * 我的宿舍（当前有效分配）
     */
    public Map<String, Object> mine() {
        LoginUser user = requireStudent();
        Map<String, Object> detail = assignmentMapper.selectMine(user.id());
        Map<String, Object> result = new LinkedHashMap<>();
        if (detail == null) {
            result.put("assigned", false);
            return result;
        }
        result.put("assigned", true);
        result.putAll(detail);
        return result;
    }

    private LoginUser requireStudent() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!"student".equals(user.role())) {
            throw new BizException(40300, "仅学生可参与选房");
        }
        return user;
    }

    private Map<String, Object> detail(Long assignmentId) {
        Map<String, Object> detail = assignmentMapper.selectDetailById(assignmentId);
        if (detail == null) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("assignmentId", assignmentId);
            return fallback;
        }
        return detail;
    }

    /**
     * 判断异常链中是否包含死锁 / 锁等待超时
     */
    private boolean isDeadlock(Throwable e) {
        Throwable current = e;
        while (current != null) {
            String name = current.getClass().getSimpleName();
            String msg = current.getMessage() == null ? "" : current.getMessage().toLowerCase();
            if (name.contains("Deadlock") || name.contains("CannotAcquireLock")
                    || name.contains("PessimisticLocking")
                    || msg.contains("deadlock") || msg.contains("lock wait timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
