package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TaxonomyCreateRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称过长")
    private String name;

    private Integer sortWeight;

    /** 为空表示一级分类 */
    private Long parentId;
}
