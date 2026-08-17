package com.eatnow.module.menu.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 分类 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("category")
public class Category extends BaseEntity {

    private Long shopId;

    @NotBlank(message = "分类名称不能为空")
    private String name;
    /** 1菜品分类 2套餐分类 */
    private Integer type;
    private Integer sort;
    /** 1启用 0禁用 */
    private Integer status;
}
