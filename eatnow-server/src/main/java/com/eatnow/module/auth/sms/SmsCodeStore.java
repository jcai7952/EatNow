package com.eatnow.module.auth.sms;

import com.eatnow.common.BusinessException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 验证码内存缓存：5 分钟有效，60 秒内不可重发 */
@Component
public class SmsCodeStore {

    public static final Duration TTL = Duration.ofMinutes(5);
    public static final Duration RESEND_INTERVAL = Duration.ofSeconds(60);

    private record Entry(String code, Instant expireAt, Instant lastSentAt) {}

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    /** 记录验证码；60 秒内重复发送抛业务异常 */
    public void put(String phone, String code) {
        Instant now = Instant.now();
        Entry old = store.get(phone);
        if (old != null && old.lastSentAt().plus(RESEND_INTERVAL).isAfter(now)) {
            throw new BusinessException("发送太频繁，请稍后再试");
        }
        store.put(phone, new Entry(code, now.plus(TTL), now));
        if (store.size() > 10_000) {
            purge();
        }
    }

    /** 校验并消费；返回 true 表示通过 */
    public boolean verifyAndConsume(String phone, String code) {
        Entry e = store.get(phone);
        if (e == null || code == null) return false;
        if (e.expireAt().isBefore(Instant.now())) {
            store.remove(phone);
            return false;
        }
        if (!e.code().equals(code.trim())) return false;
        store.remove(phone);
        return true;
    }

    /** 距上次发送不足 60 秒时抛异常（用于 mock 模式限频） */
    public void checkInterval(String phone) {
        Entry old = store.get(phone);
        if (old != null && old.lastSentAt().plus(RESEND_INTERVAL).isAfter(Instant.now())) {
            throw new BusinessException("发送太频繁，请稍后再试");
        }
    }

    private void purge() {
        Instant now = Instant.now();
        store.entrySet().removeIf(en -> en.getValue().expireAt().isBefore(now));
    }
}
