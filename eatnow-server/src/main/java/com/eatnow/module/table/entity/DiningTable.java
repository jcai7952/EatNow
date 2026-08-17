package com.eatnow.module.table.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 桌台（按门店归属，桌号在门店内唯一） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dining_table")
public class DiningTable extends BaseEntity {

    private Long shopId;

    @NotBlank(message = "桌号不能为空")
    private String tableNo;
    private String area;
    @Min(value = 1, message = "座位数至少为 1")
    private Integer seats;
    /** 0空闲 1使用中 2待清理 */
    private Integer status;
    private Integer sort;
    private String remark;

    /** 进行中订单数（列表展示用） */
    @TableField(exist = false)
    private long activeOrders;
}
