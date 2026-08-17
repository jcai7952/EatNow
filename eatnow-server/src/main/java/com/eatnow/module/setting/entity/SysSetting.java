package com.eatnow.module.setting.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/** 系统设置（key-value） */
@Data
@TableName("sys_setting")
public class SysSetting implements Serializable {

    public static final String QR_BASE_URL = "qr_base_url";
    public static final String POINTS_EARN_RATE = "points_earn_rate";
    public static final String POINTS_DEDUCT_PER_YUAN = "points_deduct_per_yuan";
    public static final String POINTS_MAX_DEDUCT_RATIO = "points_max_deduct_ratio";
    public static final String REVIEW_REWARD_POINTS = "review_reward_points";

    @TableId(type = IdType.INPUT)
    private String settingKey;
    private String settingValue;
    private String remark;
}
