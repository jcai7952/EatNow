package com.eatnow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EatNowApplication {

    public static void main(String[] args) {
        SpringApplication.run(EatNowApplication.class, args);
        System.out.println("""

                ==========================================================
                  EatNow 后端启动成功
                  接口文档: http://localhost:8080/doc.html
                ==========================================================
                """);
    }
}
