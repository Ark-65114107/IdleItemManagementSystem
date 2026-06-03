package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ListingSummaryVO {

    private Long id;
    private String title;
    private String coverUri;
    private String taxonomyName;
    private String moderationStatus;
    private String tradeStatus;
    private String rejectReason;
    private LocalDateTime createdAt;
    private String offShelfReason;
    private LocalDateTime offShelfAt;
}
