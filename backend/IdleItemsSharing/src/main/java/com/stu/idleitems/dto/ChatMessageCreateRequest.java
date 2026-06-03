package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatMessageCreateRequest {

    @NotBlank(message = "消息内容不能为空")
    private String contentBody;
}
