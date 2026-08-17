package com.eatnow.module.auth.sms;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.dysmsapi20170525.models.SendSmsResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.eatnow.common.BusinessException;
import com.eatnow.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 阿里云短信（dysmsapi20170525）：随机 6 位验证码，模板参数 {"code":"xxxxxx"} */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.sms", name = "provider", havingValue = "aliyun")
public class AliyunSmsService implements SmsService {

    public static final String PROVIDER = "aliyun";

    private final SmsCodeStore store;
    private final AppProperties.Sms.Aliyun cfg;
    private volatile Client client;

    public AliyunSmsService(SmsCodeStore store, AppProperties appProperties) {
        this.store = store;
        this.cfg = appProperties.getSms().getAliyun();
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public void sendCode(String phone) {
        if (StrUtil.isBlank(cfg.getAccessKeyId()) || StrUtil.isBlank(cfg.getAccessKeySecret())
                || StrUtil.isBlank(cfg.getSignName()) || StrUtil.isBlank(cfg.getTemplateCode())) {
            throw new BusinessException("短信服务未配置（accessKeyId/accessKeySecret/signName/templateCode）");
        }
        store.checkInterval(phone);
        String code = RandomUtil.randomNumbers(6);
        try {
            SendSmsRequest req = new SendSmsRequest()
                    .setPhoneNumbers(phone)
                    .setSignName(cfg.getSignName())
                    .setTemplateCode(cfg.getTemplateCode())
                    .setTemplateParam("{\"code\":\"" + code + "\"}");
            SendSmsResponse resp = client().sendSms(req);
            SendSmsResponseBody body = resp.getBody();
            if (body == null || !"OK".equalsIgnoreCase(body.getCode())) {
                String msg = body == null ? "空响应" : body.getCode() + " " + body.getMessage();
                log.warn("[SMS-ALIYUN] 发送失败 phone={} {}", phone, msg);
                throw new BusinessException("短信发送失败：" + msg);
            }
            log.info("[SMS-ALIYUN] 发送成功 phone={} bizId={}", phone, body.getBizId());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("[SMS-ALIYUN] 调用异常 phone={}", phone, e);
            throw new BusinessException("短信发送失败：" + e.getMessage());
        }
        store.put(phone, code);
    }

    @Override
    public void verify(String phone, String code) {
        if (!store.verifyAndConsume(phone, code)) {
            throw new BusinessException("验证码错误或已过期");
        }
    }

    private Client client() throws Exception {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    Config config = new Config()
                            .setAccessKeyId(cfg.getAccessKeyId())
                            .setAccessKeySecret(cfg.getAccessKeySecret());
                    config.endpoint = StrUtil.blankToDefault(cfg.getEndpoint(), "dysmsapi.aliyuncs.com");
                    client = new Client(config);
                }
            }
        }
        return client;
    }
}
