package com.eatnow.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaHttpMethod;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.eatnow.common.LoginHelper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 路由鉴权（v2）：
 * - /api/admin/**                                          需要管理员身份（a_ 前缀）
 * - /api/admin/shops/**（GET 列表除外）、/api/admin/setting/**   需要 SUPER
 * - /api/admin/employee/**、PUT /api/admin/shop/config、
 *   /api/admin/coupon/**、/api/admin/rider/**                 需要 SUPER 或 ADMIN
 * - /api/app/user|address|order|cart|coupon|points|review/**  需要顾客身份（u_ 前缀），GET /api/app/review/list 公开
 * - /api/rider/**                                          需要骑手身份（r_ 前缀）
 * - /api/upload/**                                         任一登录身份
 * - 其余（登录、门店/菜单/桌台浏览、支付回调、/ws/**、/upload/**、/seed/**、文档）公开
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
            // CORS 预检直接放行
            SaRouter.match(SaHttpMethod.OPTIONS).stop();

            // 管理端接口
            SaRouter.match("/api/admin/**").check(r -> LoginHelper.requireAdmin());
            // 门店管理（GET /api/admin/shops 列表对所有管理员开放，非 SUPER 只返回本店，用于切换器）
            SaRouter.match("/api/admin/shops/**").notMatch(SaHttpMethod.GET)
                    .check(r -> LoginHelper.requireAnyRole(LoginHelper.ROLE_SUPER));
            SaRouter.match("/api/admin/setting/**").check(r -> LoginHelper.requireAnyRole(LoginHelper.ROLE_SUPER));
            SaRouter.match("/api/admin/employee/**", "/api/admin/coupon/**", "/api/admin/rider/**")
                    .check(r -> LoginHelper.requireAnyRole(LoginHelper.ROLE_SUPER, LoginHelper.ROLE_ADMIN));
            SaRouter.match(SaHttpMethod.PUT).match("/api/admin/shop/config")
                    .check(r -> LoginHelper.requireAnyRole(LoginHelper.ROLE_SUPER, LoginHelper.ROLE_ADMIN));

            // 顾客私有接口（评价列表公开）
            SaRouter.match("/api/app/user/**", "/api/app/address/**", "/api/app/order/**", "/api/app/cart/**",
                            "/api/app/coupon/**", "/api/app/points/**", "/api/app/review/**")
                    .notMatch("/api/app/review/list")
                    .check(r -> LoginHelper.requireUser());

            // 骑手端
            SaRouter.match("/api/rider/**").check(r -> LoginHelper.requireRider());

            // 上传：任一登录身份
            SaRouter.match("/api/upload/**").check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**").order(-50);
    }
}
