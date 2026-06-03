package com.stu.idleitems.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PublicListingCardVO {

    private Long id;
    private String title;
    private String coverUri;
    private String taxonomyName;
    private LocalDateTime firstVisibleAt;
    private String ownerDisplayName;
}
