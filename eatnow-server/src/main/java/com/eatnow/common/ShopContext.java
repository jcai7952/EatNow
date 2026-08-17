package com.eatnow.common;

/**
 * 当前门店上下文（ThreadLocal）。
 * 由 ShopContextInterceptor 在每个请求开始时解析：X-Shop-Id 头 → shopId 参数 → 非 SUPER 管理员的所属门店 → 默认 1；
 * 请求结束时清理。非 Web 线程（定时任务 / 异步）未设置时返回默认门店 1。
 */
public final class ShopContext {

    public static final long DEFAULT_SHOP_ID = 1L;

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private ShopContext() {
    }

    public static void set(Long shopId) {
        HOLDER.set(shopId);
    }

    /** 当前门店 id，未设置时返回默认门店 1 */
    public static Long get() {
        Long id = HOLDER.get();
        return id == null ? DEFAULT_SHOP_ID : id;
    }

    /** 是否已显式设置（未设置时 get() 返回默认值） */
    public static boolean isSet() {
        return HOLDER.get() != null;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
