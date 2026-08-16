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
                .description("认证、门店、桌台、菜单（分类/菜品/套餐）、订单、顾客/地址、员工、统计、上传")
                .version("1.0.0"));
    }
}
