package com.eatnow.module.employee.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 管理端员工 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("admin_user")
public class AdminUser extends BaseEntity {

    /** 所属门店，NULL = 总部（SUPER） */
    private Long shopId;

    private String username;

    @JsonIgnore
    private String password;

    private String name;
    private String phone;
    private String avatar;
    /** SUPER / ADMIN / STAFF */
    private String role;
    /** 1启用 0禁用 */
    private Integer status;
    private LocalDateTime lastLoginTime;

    /** 门店名（展示） */
    @TableField(exist = false)
    private String shopName;
}
