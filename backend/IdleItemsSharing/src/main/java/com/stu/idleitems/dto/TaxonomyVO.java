package com.stu.idleitems.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TaxonomyVO {

    private Long id;
    private Long parentId;
    private String name;
    private String fullPath;
    private Integer level;
    private Integer sortWeight;
    private Boolean enabled;
    private List<TaxonomyVO> children = new ArrayList<>();
}
