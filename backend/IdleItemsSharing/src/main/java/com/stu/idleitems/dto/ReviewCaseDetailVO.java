package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class ReviewCaseDetailVO {

    private Long caseId;
    private Long listingId;
    private Integer caseSeq;
    private String caseType;
    private String caseStatus;
    private String titleSnapshot;
    private String descriptionSnapshot;
    private String rejectReason;
    private ListingDetailVO listing;
}
