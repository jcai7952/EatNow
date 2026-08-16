package com.eatnow.module.shop.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 门店配置（单行，id=1） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("shop_config")
public class ShopConfig extends BaseEntity {

    public static final long SHOP_ID = 1L;

    @NotBlank(message = "门店名称不能为空")
    private String name;
    private String logo;
    private String phone;
    private String address;
    private String announcement;
    /** 营业时间，如 10:00-22:00 */
    private String businessHours;
    /** 1营业中 0已打烊 */
    private Integer openStatus;

    @NotNull(message = "配送费不能为空")
    @DecimalMin(value = "0", message = "配送费不能为负数")
    private BigDecimal deliveryFee;

    @NotNull(message = "起送金额不能为空")
    @DecimalMin(value = "0", message = "起送金额不能为负数")
    private BigDecimal minDeliveryAmount;

    @NotNull(message = "打包费不能为空")
    @DecimalMin(value = "0", message = "打包费不能为负数")
    private BigDecimal packingFee;

    /** 桌台二维码基址，如 http://localhost:5320/#/ */
    private String qrBaseUrl;
}
