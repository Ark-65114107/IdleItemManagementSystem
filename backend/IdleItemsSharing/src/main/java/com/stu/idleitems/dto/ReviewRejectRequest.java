package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewRejectRequest {

    @NotBlank(message = "请填写驳回原因")
    @Size(max = 500, message = "驳回原因过长")
    private String rejectReason;
}
