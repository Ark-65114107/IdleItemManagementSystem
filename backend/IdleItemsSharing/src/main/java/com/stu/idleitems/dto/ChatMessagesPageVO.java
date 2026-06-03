package com.stu.idleitems.dto;

import lombok.Data;

import java.util.List;

@Data
public class ChatMessagesPageVO {

    private List<ChatMessageVO> messages;
    private boolean hasMore;
    private ConversationVO conversation;
}
