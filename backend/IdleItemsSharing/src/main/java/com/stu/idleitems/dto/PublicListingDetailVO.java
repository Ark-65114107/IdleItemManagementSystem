package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PublicListingDetailVO {

    private Long id;
    private String title;
    private String description;
    private Long taxonomyId;
    private String taxonomyName;
    private String tradeStatus;
    private String coverUri;
    private List<AttachmentVO> attachments;
    private Long ownerId;
    private String ownerDisplayName;
    private Integer viewCount;
    private LocalDateTime firstVisibleAt;
    private LocalDateTime createdAt;
}
