package com.eatnow.module.auth.sms;

import com.eatnow.common.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 模拟短信：不发真实短信，验证码固定 123456（无需先发送即可通过校验） */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.sms", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockSmsService implements SmsService {

    public static final String PROVIDER = "mock";
    public static final String MOCK_CODE = "123456";

    private final SmsCodeStore store;

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public void sendCode(String phone) {
        store.put(phone, MOCK_CODE);
        log.info("[SMS-MOCK] 向 {} 发送验证码 {}", phone, MOCK_CODE);
    }

    @Override
    public void verify(String phone, String code) {
        if (MOCK_CODE.equals(code == null ? null : code.trim())) {
            store.verifyAndConsume(phone, code);
            return;
        }
        throw new BusinessException("验证码错误");
    }
}
