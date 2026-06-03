package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class ChatWsMessagePayload {

    private Long conversationId;
    private ChatMessageVO message;
}
