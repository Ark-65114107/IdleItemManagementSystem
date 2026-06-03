package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ConversationCreateRequest {

    @NotNull(message = "listingId 不能为空")
    private Long listingId;
}
