package com.hnau.campus.interceptor;

import com.hnau.campus.common.LoginUser;
import com.hnau.campus.common.RequiresPerm;
import com.hnau.campus.common.UserContext;
import com.hnau.campus.service.PermissionService;
import com.hnau.campus.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：校验 Authorization 头中的令牌并写入用户上下文，随后校验接口权限
 * <p>标注 {@code @RequiresPerm} 的接口按角色-菜单授权校验；未标注的接口沿用 {@link PermissionPolicy} 的路径矩阵兜底。</p>
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    private final PermissionPolicy permissionPolicy;

    private final PermissionService permissionService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : header;
        LoginUser user = jwtUtil.parse(token);
        if (user == null) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, 401, "登录已失效，请重新登录");
            return false;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String requiredPerm = resolvePerm(handler);
        boolean allowed = requiredPerm != null
                ? permissionService.hasPerm(user.role(), requiredPerm)
                : permissionPolicy.allowed(request.getMethod(), path, user.role());
        if (!allowed) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN, 403, "当前账号无权访问该功能");
            return false;
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    /** 读取方法或类上的权限标识，未标注返回 null */
    private String resolvePerm(Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return null;
        }
        RequiresPerm annotation = handlerMethod.getMethodAnnotation(RequiresPerm.class);
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequiresPerm.class);
        }
        return annotation == null ? null : annotation.value();
    }

    /** 输出统一结构的错误响应 */
    private void writeJson(HttpServletResponse response, int httpStatus, int code, String msg) throws Exception {
        response.setStatus(httpStatus);
        response.setContentType("application/json;charset=UTF-8");
        response.getOutputStream().write(
                ("{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}").getBytes(StandardCharsets.UTF_8));
    }
}