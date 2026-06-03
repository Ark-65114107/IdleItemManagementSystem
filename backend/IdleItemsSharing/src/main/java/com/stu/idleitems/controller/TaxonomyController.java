package com.stu.idleitems.controller;

import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.TaxonomyVO;
import com.stu.idleitems.service.TaxonomyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/taxonomies")
@RequiredArgsConstructor
public class TaxonomyController {

    private final TaxonomyService taxonomyService;

    @GetMapping
    public Result<List<TaxonomyVO>> listEnabled() {
        return Result.ok(taxonomyService.listEnabled());
    }
}
