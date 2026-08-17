package com.eatnow.module.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 用户优惠券（领取记录；表无 create_time/update_time，故不继承 BaseEntity） */
@Data
@TableName("user_coupon")
public class UserCoupon implements Serializable {

    public static final int STATUS_UNUSED = 0;
    public static final int STATUS_USED = 1;
    public static final int STATUS_EXPIRED = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long couponId;
    private String couponName;
    private BigDecimal threshold;
    private BigDecimal amount;
    /** 0未使用 1已使用 2已过期 */
    private Integer status;
    private LocalDateTime receiveTime;
    private LocalDateTime expireTime;
    private LocalDateTime useTime;
    private Long orderId;

    /** 券所属门店（NULL 通用），来自模板 */
    @TableField(exist = false)
    private Long shopId;
    @TableField(exist = false)
    private String description;
    @TableField(exist = false)
    private String userPhone;
    @TableField(exist = false)
    private String userNickname;
    @TableField(exist = false)
    private String orderNo;
}
