package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ListingForceOffShelfRequest {

    @NotBlank(message = "请填写下架原因")
    @Size(max = 255, message = "下架原因过长")
    private String reason;
}
