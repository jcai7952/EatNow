package com.eatnow.config;

import cn.hutool.core.util.StrUtil;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.ShopContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 解析当前门店并写入 ShopContext（不要求登录）：
 * 1. 已登录且为非 SUPER 管理员 → 强制为其所属门店（忽略请求头）
 * 2. 否则 请求头 X-Shop-Id → 查询参数 shopId
 * 3. 否则默认 1
 */
@Slf4j
@Component
public class ShopContextInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Shop-Id";
    public static final String PARAM = "shopId";

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        Long shopId = null;
        boolean forced = false;
        try {
            if (LoginHelper.isAdmin() && !LoginHelper.ROLE_SUPER.equals(LoginHelper.adminRole())) {
                shopId = LoginHelper.adminShopId();
                forced = true;
            }
        } catch (Exception e) {
            // token 无效等情况按未登录处理，交给后续鉴权拦截器
            log.debug("解析管理员门店失败: {}", e.getMessage());
        }
        if (!forced) {
            shopId = parse(request.getHeader(HEADER));
            if (shopId == null) {
                shopId = parse(request.getParameter(PARAM));
            }
        }
        ShopContext.set(shopId == null ? ShopContext.DEFAULT_SHOP_ID : shopId);
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, Exception ex) {
        ShopContext.clear();
    }

    private static Long parse(String v) {
        if (StrUtil.isBlank(v)) return null;
        try {
            long id = Long.parseLong(v.trim());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
