package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_participation")
public class ShareParticipation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listingId;
    private Long applicantAccountId;
    private String applyMessage;
    private String participationStatus;
    private LocalDateTime appliedAt;
    private LocalDateTime decidedAt;
    private LocalDateTime cancelledAt;
}
