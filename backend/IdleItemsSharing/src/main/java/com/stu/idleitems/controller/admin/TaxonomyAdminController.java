package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.TaxonomyCreateRequest;
import com.stu.idleitems.dto.TaxonomyStatusRequest;
import com.stu.idleitems.dto.TaxonomyUpdateRequest;
import com.stu.idleitems.dto.TaxonomyVO;
import com.stu.idleitems.service.TaxonomyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/taxonomies")
@RequiredArgsConstructor
public class TaxonomyAdminController {

    private final TaxonomyService taxonomyService;

    @GetMapping
    public Result<List<TaxonomyVO>> listAll() {
        return Result.ok(taxonomyService.listAll());
    }

    @GetMapping("/{id}")
    public Result<TaxonomyVO> getById(@PathVariable Long id) {
        return Result.ok(taxonomyService.getById(id));
    }

    @PostMapping
    public Result<TaxonomyVO> create(@Valid @RequestBody TaxonomyCreateRequest request) {
        return Result.ok(taxonomyService.create(request));
    }

    @PutMapping("/{id}")
    public Result<TaxonomyVO> update(@PathVariable Long id, @Valid @RequestBody TaxonomyUpdateRequest request) {
        return Result.ok(taxonomyService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public Result<TaxonomyVO> updateStatus(@PathVariable Long id, @Valid @RequestBody TaxonomyStatusRequest request) {
        return Result.ok(taxonomyService.updateStatus(id, Boolean.TRUE.equals(request.getEnabled())));
    }
}
