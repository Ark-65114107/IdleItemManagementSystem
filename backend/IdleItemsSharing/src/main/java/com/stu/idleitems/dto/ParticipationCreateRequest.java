package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ParticipationCreateRequest {

    @NotNull(message = "发布ID不能为空")
    private Long listingId;

    @Size(max = 500, message = "申请备注过长")
    private String applyMessage;
}
