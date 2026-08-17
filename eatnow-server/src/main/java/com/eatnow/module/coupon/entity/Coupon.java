package com.eatnow.module.coupon.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 优惠券模板 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("coupon")
public class Coupon extends BaseEntity {

    /** 固定日期 */
    public static final int VALID_TYPE_FIXED = 1;
    /** 领取后 N 天 */
    public static final int VALID_TYPE_DAYS = 2;

    /** NULL = 全部门店通用 */
    private Long shopId;

    @NotBlank(message = "优惠券名称不能为空")
    private String name;

    /** 满多少可用，0 无门槛 */
    @DecimalMin(value = "0", message = "门槛不能为负数")
    private BigDecimal threshold;

    @NotNull(message = "减免金额不能为空")
    @DecimalMin(value = "0.01", message = "减免金额必须大于 0")
    private BigDecimal amount;

    /** 发放总量，-1 不限 */
    private Integer total;
    /** 已领取 */
    private Integer issued;
    /** 每人限领 */
    private Integer perUserLimit;
    /** 1固定日期 2领取后N天 */
    private Integer validType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer validDays;
    /** 1上架 0下架 */
    private Integer status;
    private String description;

    /** 当前用户已领张数（领券中心） */
    @TableField(exist = false)
    private Integer receivedCount;
    /** 当前用户是否还能领 */
    @TableField(exist = false)
    private Boolean canReceive;
    /** 门店名（NULL 为全部门店） */
    @TableField(exist = false)
    private String shopName;
}
