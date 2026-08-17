package com.eatnow.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import com.eatnow.common.StringListTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/** 订单评价（images 为 JSON 数组） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "order_review", autoResultMap = true)
public class OrderReview extends BaseEntity {

    private Long orderId;
    private Long userId;
    private Long shopId;
    /** 1-5 星 */
    private Integer rating;
    private String content;

    @TableField(typeHandler = StringListTypeHandler.class)
    private List<String> images;

    private String reply;
    private LocalDateTime replyTime;
    /** 1显示 0隐藏 */
    private Integer status;

    // ---- 展示字段
    @TableField(exist = false)
    private String orderNo;
    @TableField(exist = false)
    private Integer orderType;
    @TableField(exist = false)
    private String orderTypeLabel;
    /** 明细名称拼接 */
    @TableField(exist = false)
    private String items;
    /** 脱敏昵称（顾客端）/ 完整昵称（管理端） */
    @TableField(exist = false)
    private String userNickname;
    @TableField(exist = false)
    private String userAvatar;
    @TableField(exist = false)
    private String userPhone;
    @TableField(exist = false)
    private String shopName;
}
