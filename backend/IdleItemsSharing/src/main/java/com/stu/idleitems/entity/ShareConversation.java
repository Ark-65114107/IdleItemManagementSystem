package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_conversation")
public class ShareConversation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listingId;
    private Long ownerAccountId;
    private Long peerAccountId;
    private String convStatus;
    private String lastMessagePreview;
    private LocalDateTime lastMessageAt;
    private Integer ownerUnreadCount;
    private Integer peerUnreadCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
