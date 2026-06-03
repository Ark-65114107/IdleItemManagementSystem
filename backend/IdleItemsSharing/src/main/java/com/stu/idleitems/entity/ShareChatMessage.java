package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_chat_message")
public class ShareChatMessage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private Long senderAccountId;
    private String contentType;
    private String contentBody;
    private Integer isRead;
    private LocalDateTime sentAt;
}
