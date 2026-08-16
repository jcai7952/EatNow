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
 * 路由鉴权：
 * - /api/admin/**                    需要管理员身份（a_ 前缀）
 * - /api/admin/employee/**、PUT /api/admin/shop/config  需要 ADMIN 角色
 * - /api/app/user|address|order/**   需要顾客身份（u_ 前缀）
 * - /api/upload/**                   任一登录身份
 * - 其余（登录、门店/菜单/桌台浏览、/upload/**、/seed/**、文档）公开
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
            SaRouter.match("/api/admin/employee/**").check(r -> LoginHelper.requireRole(LoginHelper.ROLE_ADMIN));
            SaRouter.match(SaHttpMethod.PUT).match("/api/admin/shop/config")
                    .check(r -> LoginHelper.requireRole(LoginHelper.ROLE_ADMIN));

            // 顾客私有接口
            SaRouter.match("/api/app/user/**", "/api/app/address/**", "/api/app/order/**")
                    .check(r -> LoginHelper.requireUser());

            // 上传：任一登录身份
            SaRouter.match("/api/upload/**").check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**");
    }
}
