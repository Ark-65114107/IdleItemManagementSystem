package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.AvatarUriVO;
import com.stu.idleitems.service.DefaultAvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/settings/default-avatar")
@RequiredArgsConstructor
public class AdminDefaultAvatarController {

    private final DefaultAvatarService defaultAvatarService;

    @GetMapping
    public Result<AvatarUriVO> get() {
        return Result.ok(defaultAvatarService.get());
    }

    @PostMapping
    public Result<AvatarUriVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(defaultAvatarService.upload(file));
    }

    @DeleteMapping
    public Result<Void> clear() {
        defaultAvatarService.clear();
        return Result.ok();
    }
}
