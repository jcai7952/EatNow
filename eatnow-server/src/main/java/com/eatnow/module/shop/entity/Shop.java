package com.eatnow.module.shop.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 门店（v2 多门店：id=1 为总店） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("shop")
public class Shop extends BaseEntity {

    @NotBlank(message = "门店名称不能为空")
    private String name;
    private String logo;
    private String phone;
    private String address;
    /** 经度 */
    private BigDecimal longitude;
    /** 纬度 */
    private BigDecimal latitude;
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

    /** 配送范围（公里），默认 5 */
    @DecimalMin(value = "0", message = "配送范围不能为负数")
    private BigDecimal deliveryRangeKm;
    /** 云打印机 SN */
    private String printerSn;
    /** 1启用 0停用 */
    private Integer status;
    private Integer sort;

    /** 显示中评价均分（1 位小数） */
    @TableField(exist = false)
    private Double rating;
    /** 评价数 */
    @TableField(exist = false)
    private long reviewCount;
    /** 与顾客的距离（公里），无坐标为 null */
    @TableField(exist = false)
    private Double distanceKm;
    /** 桌台二维码基址（来自 sys_setting.qr_base_url，兼容 v1 门店设置页） */
    @TableField(exist = false)
    private String qrBaseUrl;
}
