package com.eatnow.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 顾客（小程序用户） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_user")
public class AppUser extends BaseEntity {

    private String openid;
    private String phone;
    private String nickname;
    private String avatar;
    /** 0未知 1男 2女 */
    private Integer gender;
    /** 积分余额 */
    private Integer points;
    /** 1正常 0禁用 */
    private Integer status;
    private LocalDateTime lastLoginTime;
}
