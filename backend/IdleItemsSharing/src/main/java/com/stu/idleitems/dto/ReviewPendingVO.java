package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewPendingVO {

    private Long caseId;
    private Long listingId;
    private Integer caseSeq;
    private String caseType;
    private String titleSnapshot;
    private String caseStatus;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private String rejectReason;
    private String ownerDisplayName;
    private String taxonomyName;
    private String coverUri;
}
