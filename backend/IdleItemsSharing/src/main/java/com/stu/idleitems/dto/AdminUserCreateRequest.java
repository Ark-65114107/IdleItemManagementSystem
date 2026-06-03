package com.stu.idleitems.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminUserCreateRequest {

    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 64, message = "登录名长度为3-64")
    private String loginName;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度为6-32")
    private String password;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 64, message = "昵称过长")
    private String displayName;

    @Size(max = 20, message = "手机号过长")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "MEMBER|ADMIN", message = "角色只能是 MEMBER 或 ADMIN")
    private String roleCode;

    @Pattern(regexp = "ACTIVE|FROZEN|CLOSED", message = "状态无效")
    private String accountState;
}
