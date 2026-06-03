package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_review_case")
public class ShareReviewCase {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listingId;
    private Integer caseSeq;
    private String caseType;
    private String titleSnapshot;
    private String descriptionSnapshot;
    private String caseStatus;
    private String rejectReason;
    private Long reviewerAccountId;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
}
