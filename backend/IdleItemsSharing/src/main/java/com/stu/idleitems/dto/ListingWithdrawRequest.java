package com.stu.idleitems.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ListingWithdrawRequest {

    @Size(max = 255, message = "下架原因过长")
    private String reason;
}
