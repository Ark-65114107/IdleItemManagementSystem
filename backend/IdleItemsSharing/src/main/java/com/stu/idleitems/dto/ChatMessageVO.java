package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatMessageVO {

    private Long id;
    private Long senderAccountId;
    private String contentType;
    private String contentBody;
    private Boolean isRead;
    private LocalDateTime sentAt;
    private Boolean mine;
}
