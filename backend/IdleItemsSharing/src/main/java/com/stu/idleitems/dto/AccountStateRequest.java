package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AccountStateRequest {

    @NotBlank(message = "账号状态不能为空")
    private String accountState;
}
