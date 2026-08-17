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

    private Long shopId;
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
    /** 商品金额 */
    private BigDecimal amount;
    private BigDecimal packingFee;
    private BigDecimal deliveryFee;
    /** 使用的用户券 */
    private Long userCouponId;
    /** 优惠券抵扣 */
    private BigDecimal couponAmount;
    /** 使用积分 */
    private Integer pointsUsed;
    /** 积分抵扣金额 */
    private BigDecimal pointsAmount;
    /** 实付 = amount + packingFee + deliveryFee - couponAmount - pointsAmount（不低于 0） */
    private BigDecimal totalAmount;
    private String remark;
    private Integer tablewareNumber;
    private String cancelReason;
    /** 是否已评价 */
    private Integer reviewed;
    /** 骑手（外卖单） */
    private Long riderId;
    private String riderName;
    /** 0待派单 1待取餐 2配送中 3已送达 */
    private Integer deliveryStatus;
    private LocalDateTime assignTime;
    private LocalDateTime pickupTime;
    private LocalDateTime deliverTime;
    private LocalDateTime payTime;
    private LocalDateTime acceptTime;
    private LocalDateTime readyTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
}
