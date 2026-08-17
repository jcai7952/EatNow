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
    private Wx wx = new Wx();
    private Order order = new Order();
    private Pay pay = new Pay();
    private Sms sms = new Sms();
    private Printer printer = new Printer();

    /** 微信小程序登录 */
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

    /** 支付：mock | wechat */
    @Data
    public static class Pay {
        private String provider = "mock";
        private Wechat wechat = new Wechat();

        @Data
        public static class Wechat {
            /** 小程序 appid */
            private String appid = "";
            /** 商户号 */
            private String mchId = "";
            /** APIv3 密钥 */
            private String apiV3Key = "";
            /** 商户私钥 apiclient_key.pem 路径 */
            private String privateKeyPath = "";
            /** 商户证书 apiclient_cert.pem 路径 */
            private String privateCertPath = "";
            /** 支付结果回调地址（公网可达） */
            private String notifyUrl = "";
        }
    }

    /** 短信：mock | aliyun */
    @Data
    public static class Sms {
        private String provider = "mock";
        private Aliyun aliyun = new Aliyun();

        @Data
        public static class Aliyun {
            private String accessKeyId = "";
            private String accessKeySecret = "";
            private String signName = "";
            private String templateCode = "";
            private String endpoint = "dysmsapi.aliyuncs.com";
        }
    }

    /** 云打印：log | feieyun */
    @Data
    public static class Printer {
        private String provider = "log";
        /** 支付成功后自动打印小票 */
        private boolean autoPrint = true;
        private Feieyun feieyun = new Feieyun();

        @Data
        public static class Feieyun {
            /** 飞鹅云后台注册账号 */
            private String user = "";
            /** 飞鹅云 UKEY */
            private String ukey = "";
            private String url = "https://api.feieyun.cn/Api/Open/";
        }
    }
}
