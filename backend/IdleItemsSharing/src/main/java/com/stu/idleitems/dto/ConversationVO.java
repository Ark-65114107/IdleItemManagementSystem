package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationVO {

    private Long id;
    private Long listingId;
    private String listingTitle;
    private String listingCoverUri;
    private String listingDescriptionExcerpt;
    private String listingTradeStatus;
    private String convStatus;
    private Long ownerAccountId;
    private Long peerAccountId;
    private String counterpartDisplayName;
    private String counterpartAvatarUri;
    private Integer myUnreadCount;
    private String lastMessagePreview;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
}
