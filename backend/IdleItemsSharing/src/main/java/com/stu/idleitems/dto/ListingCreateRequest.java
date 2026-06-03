package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ListingCreateRequest {

    @NotNull(message = "请选择分类")
    private Long taxonomyId;

    @NotBlank(message = "标题不能为空")
    @Size(max = 128, message = "标题过长")
    private String title;

    @NotBlank(message = "描述不能为空")
    @Size(max = 5000, message = "描述过长")
    private String description;

    @NotBlank(message = "联系方式不能为空")
    @Size(max = 64, message = "联系方式过长")
    private String contactSnapshot;

    private Integer coverSortNo;
}
