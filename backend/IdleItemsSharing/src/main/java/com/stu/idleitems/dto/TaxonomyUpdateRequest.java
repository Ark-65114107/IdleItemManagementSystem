package com.stu.idleitems.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TaxonomyUpdateRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称过长")
    private String name;

    @NotNull(message = "排序权重不能为空")
    private Integer sortWeight;

    @NotNull(message = "启用状态不能为空")
    private Boolean enabled;

    /** 为空表示调整为一级分类 */
    private Long parentId;
}
