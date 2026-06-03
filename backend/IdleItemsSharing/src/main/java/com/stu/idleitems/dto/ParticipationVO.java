package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ParticipationVO {

    private Long id;
    private Long listingId;
    private String listingTitle;
    private String listingCoverUri;
    private String listingTradeStatus;
    private Long applicantId;
    private String applicantDisplayName;
    private String applyMessage;
    private String participationStatus;
    private LocalDateTime appliedAt;
    private LocalDateTime decidedAt;
    private LocalDateTime cancelledAt;
}
