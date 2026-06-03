package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MyParticipationOnListingVO {

    private Long participationId;
    private String participationStatus;
    private LocalDateTime appliedAt;
    private Boolean canApply;
    private Boolean isOwner;
}
