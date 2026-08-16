package com.eatnow.common;

import cn.dev33.satoken.stp.StpUtil;

/**
 * 登录身份工具。
 * 顾客端 loginId = "u_{userId}"，管理端 loginId = "a_{adminId}"，
 * 两套身份共用一个 Sa-Token 实例，靠前缀区分；管理员角色存放在 Sa-Token Session 的 "role" 属性中。
 */
public final class LoginHelper {

    public static final String USER_PREFIX = "u_";
    public static final String ADMIN_PREFIX = "a_";
    public static final String SESSION_ROLE = "role";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_STAFF = "STAFF";

    private LoginHelper() {
    }

    /** 顾客登录 */
    public static String loginUser(Long userId) {
        StpUtil.login(USER_PREFIX + userId);
        return StpUtil.getTokenValue();
    }

    /** 管理员登录（角色写入 Session） */
    public static String loginAdmin(Long adminId, String role) {
        StpUtil.login(ADMIN_PREFIX + adminId);
        StpUtil.getSession().set(SESSION_ROLE, role);
        return StpUtil.getTokenValue();
    }

    public static boolean isUser() {
        return StpUtil.isLogin() && StpUtil.getLoginIdAsString().startsWith(USER_PREFIX);
    }

    public static boolean isAdmin() {
        return StpUtil.isLogin() && StpUtil.getLoginIdAsString().startsWith(ADMIN_PREFIX);
    }

    /** 当前登录顾客 id；非顾客身份则抛业务异常 */
    public static Long userId() {
        String loginId = StpUtil.getLoginIdAsString();
        if (!loginId.startsWith(USER_PREFIX)) {
            throw new BusinessException(Result.UNAUTHORIZED, "请先登录");
        }
        return Long.parseLong(loginId.substring(USER_PREFIX.length()));
    }

    /** 当前登录管理员 id；非管理员身份则抛业务异常 */
    public static Long adminId() {
        String loginId = StpUtil.getLoginIdAsString();
        if (!loginId.startsWith(ADMIN_PREFIX)) {
            throw new BusinessException(Result.UNAUTHORIZED, "请使用管理员账号登录");
        }
        return Long.parseLong(loginId.substring(ADMIN_PREFIX.length()));
    }

    /** 当前管理员角色（ADMIN / STAFF） */
    public static String adminRole() {
        Object role = StpUtil.getSession().get(SESSION_ROLE);
        return role == null ? ROLE_STAFF : role.toString();
    }

    public static void requireUser() {
        StpUtil.checkLogin();
        userId();
    }

    public static void requireAdmin() {
        StpUtil.checkLogin();
        adminId();
    }

    /** 要求管理员具备指定角色 */
    public static void requireRole(String role) {
        requireAdmin();
        if (!role.equals(adminRole())) {
            throw new BusinessException(Result.FORBIDDEN, "无权限执行该操作");
        }
    }
}
