package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminListingSummaryVO {

    private Long id;
    private String title;
    private String coverUri;
    private String ownerDisplayName;
    private String taxonomyName;
    private String moderationStatus;
    private String tradeStatus;
    private String offShelfBy;
    private String offShelfReason;
    private LocalDateTime offShelfAt;
    private LocalDateTime createdAt;
}
