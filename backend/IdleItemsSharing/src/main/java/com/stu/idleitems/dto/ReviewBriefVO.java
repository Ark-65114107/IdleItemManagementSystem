package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewBriefVO {

    private Long caseId;
    private Integer caseSeq;
    private String caseType;
    private String caseStatus;
    private String rejectReason;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
}
