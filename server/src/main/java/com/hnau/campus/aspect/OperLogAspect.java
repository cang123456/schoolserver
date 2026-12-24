package com.hnau.campus.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.OperLog;
import com.hnau.campus.common.R;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.entity.SysOperLog;
import com.hnau.campus.service.OperLogService;
import com.hnau.campus.util.ClientUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/**
 * 操作日志切面：拦截标注 {@link OperLog} 的方法，记录请求参数、结果、耗时与异常
 */
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    private static final int MAX_TEXT = 2000;

    private final OperLogService operLogService;

    private final ObjectMapper objectMapper;

    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint point, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = point.proceed();
            return result;
        } catch (Throwable e) {
            error = e;
            throw e;
        } finally {
            try {
                operLogService.saveAsync(build(point, operLog, result, error, System.currentTimeMillis() - start));
            } catch (Exception ignored) {
                // 日志记录失败不影响主流程
            }
        }
    }

    /** 组装日志实体 */
    private SysOperLog build(ProceedingJoinPoint point, OperLog operLog, Object result,
                             Throwable error, long costTime) {
        SysOperLog log = new SysOperLog();
        MethodSignature signature = (MethodSignature) point.getSignature();
        log.setTitle(operLog.title());
        log.setBusinessType(operLog.type().name());
        log.setMethod(signature.getDeclaringTypeName() + "." + signature.getName());
        HttpServletRequest request = ClientUtils.currentRequest();
        if (request != null) {
            log.setRequestMethod(request.getMethod());
            log.setOperUrl(ClientUtils.getRequestPath(request));
        }
        LoginUser user = UserContext.get();
        if (user != null) {
            log.setOperUserId(user.id());
            log.setOperName(user.realName() != null ? user.realName() : user.username());
        }
        log.setOperIp(ClientUtils.clientIp(request));
        log.setOperParam(truncate(toJson(point.getArgs())));
        log.setJsonResult(truncate(toJson(resultData(result))));
        log.setStatus(error == null ? 1 : 0);
        if (error != null) {
            log.setErrorMsg(truncate(error.getMessage()));
        }
        log.setCostTime(costTime);
        log.setCreateTime(LocalDateTime.now());
        return log;
    }

    /** 统一响应体只记录 data，避免重复包裹 */
    private Object resultData(Object result) {
        if (result instanceof R<?> r) {
            return r.data();
        }
        return result;
    }

    /** 参数序列化：跳过 Servlet 对象与上传文件 */
    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof Object[] args) {
                StringBuilder builder = new StringBuilder("[");
                for (int i = 0; i < args.length; i++) {
                    Object arg = args[i];
                    if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                        continue;
                    }
                    if (builder.length() > 1) {
                        builder.append(", ");
                    }
                    if (arg instanceof MultipartFile file) {
                        builder.append("file:").append(file.getOriginalFilename());
                    } else {
                        builder.append(objectMapper.writeValueAsString(arg));
                    }
                }
                return builder.append("]").toString();
            }
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= MAX_TEXT ? text : text.substring(0, MAX_TEXT);
    }
}