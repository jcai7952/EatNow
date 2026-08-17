package com.eatnow.module.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 积分流水 */
@Data
@TableName("points_log")
public class PointsLog implements Serializable {

    /** 消费获得 */
    public static final int TYPE_EARN = 1;
    /** 抵扣 */
    public static final int TYPE_DEDUCT = 2;
    /** 退款扣回 */
    public static final int TYPE_REVOKE = 3;
    /** 取消退回 */
    public static final int TYPE_REFUND = 4;
    /** 评价奖励 */
    public static final int TYPE_REVIEW = 5;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    /** 正为增加，负为扣减 */
    private Integer changePoints;
    /** 变动后余额 */
    private Integer balance;
    /** 1消费获得 2抵扣 3退款扣回 4取消退回 5评价奖励 */
    private Integer type;
    private Long orderId;
    private String remark;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String typeLabel;

    public static String labelOf(Integer type) {
        if (type == null) return "";
        return switch (type) {
            case TYPE_EARN -> "消费获得";
            case TYPE_DEDUCT -> "积分抵扣";
            case TYPE_REVOKE -> "退款扣回";
            case TYPE_REFUND -> "取消退回";
            case TYPE_REVIEW -> "评价奖励";
            default -> "";
        };
    }
}
