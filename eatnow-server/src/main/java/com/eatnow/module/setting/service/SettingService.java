package com.eatnow.module.setting.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.module.setting.entity.SysSetting;
import com.eatnow.module.setting.mapper.SysSettingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 系统设置：内存缓存，保存时失效 */
@Service
@RequiredArgsConstructor
public class SettingService extends ServiceImpl<SysSettingMapper, SysSetting> {

    /** 已知设置项默认值 */
    private static final Map<String, String> DEFAULTS = Map.of(
            SysSetting.QR_BASE_URL, "http://localhost:5320/#/",
            SysSetting.POINTS_EARN_RATE, "1",
            SysSetting.POINTS_DEDUCT_PER_YUAN, "100",
            SysSetting.POINTS_MAX_DEDUCT_RATIO, "0.5",
            SysSetting.REVIEW_REWARD_POINTS, "5"
    );

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    private void ensureLoaded() {
        if (loaded) return;
        synchronized (cache) {
            if (loaded) return;
            cache.clear();
            for (SysSetting s : list()) {
                if (s.getSettingValue() != null) {
                    cache.put(s.getSettingKey(), s.getSettingValue());
                }
            }
            loaded = true;
        }
    }

    public String get(String key, String defaultValue) {
        ensureLoaded();
        String v = cache.get(key);
        if (StrUtil.isBlank(v)) {
            v = DEFAULTS.getOrDefault(key, defaultValue);
        }
        return v == null ? defaultValue : v;
    }

    public String get(String key) {
        return get(key, null);
    }

    public BigDecimal getDecimal(String key, BigDecimal defaultValue) {
        String v = get(key, null);
        if (StrUtil.isBlank(v)) return defaultValue;
        try {
            return new BigDecimal(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public int getInt(String key, int defaultValue) {
        BigDecimal v = getDecimal(key, null);
        return v == null ? defaultValue : v.intValue();
    }

    /** 全部设置（含默认项） */
    public Map<String, String> all() {
        ensureLoaded();
        Map<String, String> map = new LinkedHashMap<>();
        // 已知项按固定顺序输出
        List<String> known = List.of(SysSetting.QR_BASE_URL, SysSetting.POINTS_EARN_RATE, SysSetting.POINTS_DEDUCT_PER_YUAN,
                SysSetting.POINTS_MAX_DEDUCT_RATIO, SysSetting.REVIEW_REWARD_POINTS);
        for (String k : known) {
            map.put(k, get(k));
        }
        cache.forEach(map::putIfAbsent);
        return map;
    }

    @Transactional
    public void saveAll(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String> e : values.entrySet()) {
            String key = e.getKey() == null ? "" : e.getKey().trim();
            if (key.isEmpty() || key.length() > 50) {
                throw new BusinessException("设置项 key 不合法：" + key);
            }
            String value = e.getValue() == null ? null : e.getValue().trim();
            validate(key, value);
            SysSetting s = getById(key);
            if (s == null) {
                s = new SysSetting();
                s.setSettingKey(key);
                s.setSettingValue(value);
                save(s);
            } else {
                s.setSettingValue(value);
                updateById(s);
            }
        }
        // 失效缓存
        synchronized (cache) {
            loaded = false;
        }
    }

    public void set(String key, String value) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(key, value);
        saveAll(m);
    }

    private static void validate(String key, String value) {
        switch (key) {
            case SysSetting.POINTS_EARN_RATE, SysSetting.POINTS_DEDUCT_PER_YUAN, SysSetting.REVIEW_REWARD_POINTS -> {
                if (!isNonNegativeNumber(value)) throw new BusinessException(key + " 必须为非负数字");
            }
            case SysSetting.POINTS_MAX_DEDUCT_RATIO -> {
                if (!isNonNegativeNumber(value) || new BigDecimal(value).compareTo(BigDecimal.ONE) > 0) {
                    throw new BusinessException("points_max_deduct_ratio 取值范围 0-1");
                }
            }
            default -> { }
        }
    }

    private static boolean isNonNegativeNumber(String v) {
        if (StrUtil.isBlank(v)) return false;
        try {
            return new BigDecimal(v).signum() >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
