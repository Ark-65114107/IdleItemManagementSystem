package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminUserVO {

    private Long id;
    private String loginName;
    private String displayName;
    private String avatarUri;
    private String displayAvatarUri;
    private String phone;
    private String email;
    private String roleCode;
    private String accountState;
    private Boolean deleted;
    private LocalDateTime createdAt;
}
