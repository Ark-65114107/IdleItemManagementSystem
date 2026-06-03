package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_event_track")
public class ShareEventTrack {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long accountId;
    private String eventCode;
    private String refType;
    private Long refId;
    private LocalDateTime eventTime;
}
