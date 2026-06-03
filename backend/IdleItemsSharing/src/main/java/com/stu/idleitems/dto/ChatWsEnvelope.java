package com.stu.idleitems.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatWsEnvelope {

    private String type;
    private LocalDateTime timestamp;
    private JsonNode data;
}
