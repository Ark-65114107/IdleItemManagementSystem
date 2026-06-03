package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ListingDetailVO {

    private Long id;
    private String title;
    private String description;
    private String contactSnapshot;
    private Long taxonomyId;
    private String taxonomyName;
    private String tradeStatus;
    private String moderationStatus;
    private Long ownerId;
    private String ownerDisplayName;
    private String coverUri;
    private List<AttachmentVO> attachments;
    private ReviewBriefVO currentReview;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime firstVisibleAt;
    private String offShelfBy;
    private String offShelfReason;
    private LocalDateTime offShelfAt;
}
