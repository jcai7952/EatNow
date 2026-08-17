package com.eatnow.module.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 员工新增/编辑 */
@Data
public class EmployeeDTO {

    @NotBlank(message = "登录名不能为空")
    @Size(min = 2, max = 30, message = "登录名长度 2-30")
    private String username;

    /** 新增时必填；编辑时留空表示不修改 */
    private String password;

    @NotBlank(message = "姓名不能为空")
    private String name;

    private String phone;
    private String avatar;

    @Pattern(regexp = "SUPER|ADMIN|STAFF", message = "角色只能是 SUPER、ADMIN 或 STAFF")
    private String role = "STAFF";

    /** 所属门店：SUPER 可选（不传取当前门店上下文）；ADMIN 强制为本店；角色 SUPER 时为 null */
    private Long shopId;

    private Integer status = 1;
}
