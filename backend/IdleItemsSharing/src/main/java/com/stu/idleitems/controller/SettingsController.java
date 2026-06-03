package com.stu.idleitems.controller;

import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.AvatarUriVO;
import com.stu.idleitems.dto.SiteBrandingVO;
import com.stu.idleitems.service.DefaultAvatarService;
import com.stu.idleitems.service.SiteBrandingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final DefaultAvatarService defaultAvatarService;
    private final SiteBrandingService siteBrandingService;

    @GetMapping("/default-avatar")
    public Result<AvatarUriVO> defaultAvatar() {
        return Result.ok(defaultAvatarService.get());
    }

    @GetMapping("/site-branding")
    public Result<SiteBrandingVO> siteBranding() {
        return Result.ok(siteBrandingService.get());
    }
}
