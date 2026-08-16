package com.eatnow.module.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("orders")
public class Orders extends BaseEntity {

    private String orderNo;
    private Long userId;
    /** 1堂食 2外卖 3自取 */
    private Integer orderType;
    /** 1待支付 2待接单 3制作中 4已出餐 5已完成 6已取消 */
    private Integer status;
    /** 0未支付 1已支付 2已退款 */
    private Integer payStatus;
    /** mock / wechat */
    private String payMethod;
    private String payNo;
    private Long tableId;
    private String tableNo;
    private String pickupCode;
    private Long addressBookId;
    private String consignee;
    private String phone;
    private String address;
    private LocalDateTime expectedTime;
    private BigDecimal amount;
    private BigDecimal packingFee;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String remark;
    private Integer tablewareNumber;
    private String cancelReason;
    private LocalDateTime payTime;
    private LocalDateTime acceptTime;
    private LocalDateTime readyTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
}
