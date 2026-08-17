package com.eatnow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API 文档配置（http://localhost:8080/doc.html） */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("EatNow 餐饮点餐系统 API")
                .description("v2：多门店、认证（管理员/顾客/骑手）、门店与系统设置、桌台、菜单、购物车、订单、优惠券与积分、评价、骑手配送、打印、统计、上传、支付回调、WebSocket 推送(/ws/admin, /ws/app)")
                .version("2.0.0"));
    }
}
