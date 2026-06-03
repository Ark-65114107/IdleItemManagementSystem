package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SiteBrandingUpdateRequest {

    @NotBlank(message = "网站标题不能为空")
    @Size(max = 64, message = "网站标题过长")
    private String pageTitle;

    @NotBlank(message = "左上角标题不能为空")
    @Size(max = 64, message = "左上角标题过长")
    private String brandTitle;
}
