package com.stu.idleitems.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_operate_log")
public class ShareOperateLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorAccountId;
    private String targetType;
    private Long targetId;
    private String actionCode;
    private String actionRemark;
    private LocalDateTime createdAt;
}
