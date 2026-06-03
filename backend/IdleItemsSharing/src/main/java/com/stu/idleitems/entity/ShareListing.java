package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_listing")
public class ShareListing {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerAccountId;
    private Long taxonomyId;
    private String title;
    private String description;
    private String contactSnapshot;
    private String tradeStatus;
    private String moderationStatus;
    private Long currentReviewCaseId;
    private Long coverAttachmentId;
    private Integer viewCount;
    @Version
    private Integer versionNo;
    private String offShelfBy;
    private String offShelfReason;
    private LocalDateTime offShelfAt;
    private LocalDateTime completedAt;
    private LocalDateTime firstVisibleAt;
    private Integer isDeleted;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
