package com.eatnow.module.rider.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 骑手（按门店归属，手机号全局唯一） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rider")
public class Rider extends BaseEntity {

    private Long shopId;

    @NotBlank(message = "姓名不能为空")
    private String name;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    private String avatar;
    /** 1启用 0禁用 */
    private Integer status;
    /** 1在线 0离线 */
    private Integer online;

    @TableField(exist = false)
    private String shopName;
}
