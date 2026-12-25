package com.hnau.campus.interceptor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 接口级权限矩阵
 * <p>按「请求方法 + 路径」限定可访问角色：H5 自助接口（打卡、请假、我的考勤等）师生均可使用，
 * 管理端的写操作仅管理员（部分允许教师）可执行。未命中任何规则的接口对所有已登录用户开放。</p>
 */
@Component
public class PermissionPolicy {

    private static final Set<String> ADMIN = Set.of("admin");
    private static final Set<String> ADMIN_TEACHER = Set.of("admin", "teacher");
    private static final Set<String> ALL_ROLES = Set.of("admin", "teacher", "student");

    /** 单条规则：方法集合、路径正则、允许角色 */
    private record Rule(String methods, Pattern path, Set<String> roles) {
        boolean matches(String method, String path) {
            return methods.contains(method) && this.path.matcher(path).matches();
        }
    }

    private static final List<Rule> RULES = List.of(
            // ===== H5 自助接口：师生（及管理员）均可使用 =====
            new Rule("POST", Pattern.compile("^/attendance/check$"), ALL_ROLES),
            new Rule("GET", Pattern.compile("^/attendance/(my|today|checkin-options)$"), ALL_ROLES),
            new Rule("POST", Pattern.compile("^/leaves$"), ALL_ROLES),
            new Rule("GET", Pattern.compile("^/leaves/my$"), ALL_ROLES),
            new Rule("GET", Pattern.compile("^/grades/(my|analysis)$"), ALL_ROLES),
            new Rule("GET", Pattern.compile("^/warnings/my$"), ALL_ROLES),
            // ===== 宿舍随心选 =====
            // H5 查询：登录即可；提交选房：路径放行后在 Service 层严格校验仅学生
            new Rule("GET", Pattern.compile("^/dorm(/.*)?$"), ALL_ROLES),
            new Rule("POST", Pattern.compile("^/dorm/select$"), ALL_ROLES),
            // 兜底：/dorm 下除选房外的任何写操作一律管理员
            new Rule("POST|PUT|DELETE", Pattern.compile("^/dorm(/.*)?$"), ADMIN),
            // 管理端宿舍接口全部仅管理员
            new Rule("GET|POST|PUT|DELETE", Pattern.compile("^/admin/dorm(/.*)?$"), ADMIN),
            // ===== 管理端写操作 =====
            new Rule("GET", Pattern.compile("^/(students|teachers)(/.*)?$"), ADMIN_TEACHER),
            new Rule("POST|PUT|DELETE", Pattern.compile("^/(students|teachers|classes)(/.*)?$"), ADMIN),
            new Rule("POST|PUT|DELETE", Pattern.compile("^/(courses|classrooms)(/.*)?$"), ADMIN),
            new Rule("POST|PUT|DELETE", Pattern.compile("^/notices(/.*)?$"), ADMIN),
            new Rule("POST|PUT|DELETE", Pattern.compile("^/attendance/(records|rules)(/.*)?$"), ADMIN),
            new Rule("PUT", Pattern.compile("^/warnings/\\d+/handle$"), ADMIN),
            new Rule("POST", Pattern.compile("^/warnings/generate$"), ADMIN),
            new Rule("PUT", Pattern.compile("^/leaves/\\d+/approve$"), ADMIN_TEACHER),
            // 撤销本人请假：学生可撤销自己的，管理员可代为撤销，具体归属在 Service 层校验
            new Rule("PUT", Pattern.compile("^/leaves/\\d+/cancel$"), ALL_ROLES),
            // 文件上传：请假附件等场景三类角色都需要
            new Rule("POST", Pattern.compile("^/system/file/upload$"), ALL_ROLES),
            // 人脸：状态查询所有角色可看，录入与核验按本人账号执行
            new Rule("GET", Pattern.compile("^/face/status$"), ALL_ROLES),
            new Rule("POST", Pattern.compile("^/face/(enroll|verify)$"), ALL_ROLES),
            new Rule("POST|PUT|DELETE", Pattern.compile("^/grades(/.*)?$"), ADMIN_TEACHER),
            // ===== 平台管理端（角色/菜单/字典/参数/日志/消息中心） =====
            // 字典查询对所有登录用户开放，前端标签与下拉统一取自字典表
            new Rule("GET", Pattern.compile("^/system/dict(/.*)?$"), ALL_ROLES),
            new Rule("GET|POST|PUT|DELETE", Pattern.compile("^/system(/.*)?$"), ADMIN)
    );

    /**
     * 判断当前角色是否允许访问该接口
     *
     * @param method 请求方法
     * @param path   去掉 context-path 后的路径
     * @param role   当前登录角色
     */
    public boolean allowed(String method, String path, String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        for (Rule rule : RULES) {
            if (rule.matches(method, path)) {
                return rule.roles().contains(role);
            }
        }
        return true;
    }
}