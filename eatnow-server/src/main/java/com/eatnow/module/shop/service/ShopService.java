package com.eatnow.module.shop.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.module.shop.entity.ShopConfig;
import com.eatnow.module.shop.mapper.ShopConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ShopService extends ServiceImpl<ShopConfigMapper, ShopConfig> {

    public ShopConfig getConfig() {
        ShopConfig config = getById(ShopConfig.SHOP_ID);
        if (config == null) {
            // 兜底：数据库被清空时给出默认配置，避免前端空指针
            config = new ShopConfig();
            config.setId(ShopConfig.SHOP_ID);
            config.setName("EatNow 餐厅");
            config.setOpenStatus(1);
            config.setDeliveryFee(BigDecimal.ZERO);
            config.setMinDeliveryAmount(BigDecimal.ZERO);
            config.setPackingFee(BigDecimal.ZERO);
            config.setQrBaseUrl("http://localhost:5320/#/");
            save(config);
        }
        return config;
    }

    public ShopConfig updateConfig(ShopConfig dto) {
        ShopConfig config = getConfig();
        config.setName(dto.getName());
        config.setLogo(dto.getLogo());
        config.setPhone(dto.getPhone());
        config.setAddress(dto.getAddress());
        config.setAnnouncement(dto.getAnnouncement());
        config.setBusinessHours(dto.getBusinessHours());
        if (dto.getOpenStatus() != null) {
            config.setOpenStatus(dto.getOpenStatus());
        }
        config.setDeliveryFee(dto.getDeliveryFee());
        config.setMinDeliveryAmount(dto.getMinDeliveryAmount());
        config.setPackingFee(dto.getPackingFee());
        config.setQrBaseUrl(dto.getQrBaseUrl());
        updateById(config);
        return config;
    }

    public void updateOpenStatus(Integer openStatus) {
        if (openStatus == null || (openStatus != 0 && openStatus != 1)) {
            throw new BusinessException("营业状态参数错误");
        }
        ShopConfig config = getConfig();
        config.setOpenStatus(openStatus);
        updateById(config);
    }

    public boolean isOpen() {
        return Integer.valueOf(1).equals(getConfig().getOpenStatus());
    }
}
