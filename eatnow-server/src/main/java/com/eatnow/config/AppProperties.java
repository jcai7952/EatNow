package com.eatnow.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** application.yml 中 app.* 业务配置 */
@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** 上传目录 */
    private String uploadDir = "./data/upload";
    /** 短信 mock：万能验证码 123456 */
    private boolean smsMock = true;
    private Wx wx = new Wx();
    private Order order = new Order();

    @Data
    public static class Wx {
        private boolean mock = true;
        private String appid = "";
        private String secret = "";
    }

    @Data
    public static class Order {
        /** 未支付订单超时自动取消（分钟） */
        private int payTimeoutMinutes = 15;
    }
}
