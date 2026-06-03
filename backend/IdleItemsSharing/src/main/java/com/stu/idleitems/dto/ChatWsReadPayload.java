package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class ChatWsReadPayload {

    private Long conversationId;
    private Long readerId;
    private Integer clearedCount;
}
