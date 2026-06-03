package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class AttachmentVO {

    private Long id;
    private String uri;
    private Integer sortNo;
    private Boolean cover;
}
