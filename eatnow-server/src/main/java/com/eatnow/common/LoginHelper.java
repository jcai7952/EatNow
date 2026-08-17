package com.eatnow.common;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;

import java.util.Arrays;

/**
 * 登录身份工具。
 * 顾客端 loginId = "u_{userId}"，管理端 loginId = "a_{adminId}"，骑手端 loginId = "r_{riderId}"，
 * 三套身份共用一个 Sa-Token 实例，靠前缀区分；管理员角色 / 所属门店存放在 Sa-Token Session 的 "role" / "shopId" 属性中。
 */
public final class LoginHelper {

    public static final String USER_PREFIX = "u_";
    public static final String ADMIN_PREFIX = "a_";
    public static final String RIDER_PREFIX = "r_";
    public static final String SESSION_ROLE = "role";
    public static final String SESSION_SHOP_ID = "shopId";
    /** 总部 */
    public static final String ROLE_SUPER = "SUPER";
    /** 门店管理员 */
    public static final String ROLE_ADMIN = "ADMIN";
    /** 门店员工 */
    public static final String ROLE_STAFF = "STAFF";

    private LoginHelper() {
    }

    // ------------------------------------------------------------------ 登录

    /** 顾客登录 */
    public static String loginUser(Long userId) {
        StpUtil.login(USER_PREFIX + userId);
        return StpUtil.getTokenValue();
    }

    /** 管理员登录（角色 / 门店写入 Session） */
    public static String loginAdmin(Long adminId, String role, Long shopId) {
        StpUtil.login(ADMIN_PREFIX + adminId);
        SaSession session = StpUtil.getSession();
        session.set(SESSION_ROLE, role);
        if (shopId == null) {
            session.delete(SESSION_SHOP_ID);
        } else {
            session.set(SESSION_SHOP_ID, shopId);
        }
        return StpUtil.getTokenValue();
    }

    /** 骑手登录 */
    public static String loginRider(Long riderId) {
        StpUtil.login(RIDER_PREFIX + riderId);
        return StpUtil.getTokenValue();
    }

    // ------------------------------------------------------------------ 身份判断

    public static boolean isUser() {
        return StpUtil.isLogin() && StpUtil.getLoginIdAsString().startsWith(USER_PREFIX);
    }

    public static boolean isAdmin() {
        return StpUtil.isLogin() && StpUtil.getLoginIdAsString().startsWith(ADMIN_PREFIX);
    }

    public static boolean isRider() {
        return StpUtil.isLogin() && StpUtil.getLoginIdAsString().startsWith(RIDER_PREFIX);
    }

    /** 当前是否为总部（SUPER）管理员；未登录 / 非管理员返回 false */
    public static boolean isSuper() {
        return isAdmin() && ROLE_SUPER.equals(adminRole());
    }

    // ------------------------------------------------------------------ 取 id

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

    /** 当前登录骑手 id；非骑手身份则抛业务异常 */
    public static Long riderId() {
        String loginId = StpUtil.getLoginIdAsString();
        if (!loginId.startsWith(RIDER_PREFIX)) {
            throw new BusinessException(Result.UNAUTHORIZED, "请使用骑手账号登录");
        }
        return Long.parseLong(loginId.substring(RIDER_PREFIX.length()));
    }

    /** 当前管理员角色（SUPER / ADMIN / STAFF） */
    public static String adminRole() {
        Object role = StpUtil.getSession().get(SESSION_ROLE);
        return role == null ? ROLE_STAFF : role.toString();
    }

    /** 当前管理员所属门店 id；总部（SUPER）为 null */
    public static Long adminShopId() {
        Object v = StpUtil.getSession().get(SESSION_SHOP_ID);
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ 校验

    public static void requireUser() {
        StpUtil.checkLogin();
        userId();
    }

    public static void requireAdmin() {
        StpUtil.checkLogin();
        adminId();
    }

    public static void requireRider() {
        StpUtil.checkLogin();
        riderId();
    }

    /** 要求管理员具备指定角色 */
    public static void requireRole(String role) {
        requireAnyRole(role);
    }

    /** 要求管理员具备任一角色 */
    public static void requireAnyRole(String... roles) {
        requireAdmin();
        String current = adminRole();
        if (Arrays.stream(roles).noneMatch(current::equals)) {
            throw new BusinessException(Result.FORBIDDEN, "无权限执行该操作");
        }
    }
}
