package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class ChatWsConvStatusPayload {

    private Long conversationId;
    private String convStatus;
}
