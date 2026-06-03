package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_listing_attachment")
public class ShareListingAttachment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listingId;
    private String storageUri;
    private String mimeType;
    private Integer sortNo;
    private Integer isCover;
    private LocalDateTime createdAt;
}
