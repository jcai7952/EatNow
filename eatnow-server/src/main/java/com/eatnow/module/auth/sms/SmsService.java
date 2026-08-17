package com.eatnow.module.auth.sms;

/**
 * 短信验证码适配层：MockSmsService（固定 123456）/ AliyunSmsService（阿里云），由 app.sms.provider 选择。
 * 顾客登录与骑手登录共用。
 */
public interface SmsService {

    /** mock / aliyun */
    String provider();

    /** 发送验证码（60 秒内不可重发，5 分钟有效） */
    void sendCode(String phone);

    /** 校验验证码；不通过抛业务异常 */
    void verify(String phone, String code);
}
