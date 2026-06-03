package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.SiteBrandingUpdateRequest;
import com.stu.idleitems.dto.SiteBrandingVO;
import com.stu.idleitems.service.SiteBrandingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/settings/site-branding")
@RequiredArgsConstructor
public class AdminSiteBrandingController {

    private final SiteBrandingService siteBrandingService;

    @GetMapping
    public Result<SiteBrandingVO> get() {
        return Result.ok(siteBrandingService.get());
    }

    @PutMapping
    public Result<SiteBrandingVO> update(@Valid @RequestBody SiteBrandingUpdateRequest request) {
        return Result.ok(siteBrandingService.update(request));
    }

    @PostMapping("/logo")
    public Result<SiteBrandingVO> uploadLogo(@RequestParam("file") MultipartFile file) {
        return Result.ok(siteBrandingService.uploadLogo(file));
    }

    @DeleteMapping("/logo")
    public Result<SiteBrandingVO> clearLogo() {
        return Result.ok(siteBrandingService.clearLogo());
    }
}
