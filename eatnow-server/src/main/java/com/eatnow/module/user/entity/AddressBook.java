package com.eatnow.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 地址簿 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("address_book")
public class AddressBook extends BaseEntity {

    private Long userId;

    @NotBlank(message = "收货人不能为空")
    private String consignee;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    private String province;
    private String city;
    private String district;

    @NotBlank(message = "详细地址不能为空")
    private String detail;

    /** 经度（定位回填，可空） */
    private BigDecimal longitude;
    /** 纬度 */
    private BigDecimal latitude;

    /** 家 / 公司 / 学校 */
    private String label;
    private Integer isDefault;

    /** 拼接后的完整地址 */
    public String fullAddress() {
        StringBuilder sb = new StringBuilder();
        if (province != null) sb.append(province);
        if (city != null && !city.equals(province)) sb.append(city);
        if (district != null) sb.append(district);
        if (detail != null) sb.append(detail);
        return sb.toString();
    }
}
