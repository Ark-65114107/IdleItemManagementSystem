package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.ProfileSummaryVO;
import com.stu.idleitems.dto.ProfileUpdateRequest;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ProfileService;
import jakarta.servlet.http.HttpSession;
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
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/summary")
    public Result<ProfileSummaryVO> summary(HttpSession session) {
        Long userId = currentUserId(session);
        return Result.ok(profileService.getSummary(userId));
    }

    @PutMapping
    public Result<UserVO> update(@Valid @RequestBody ProfileUpdateRequest request, HttpSession session) {
        Long userId = currentUserId(session);
        UserVO user = profileService.updateProfile(userId, request);
        session.setAttribute(AuthConstants.SESSION_USER, user);
        return Result.ok(user);
    }

    @PostMapping("/avatar")
    public Result<UserVO> uploadAvatar(@RequestParam("file") MultipartFile file, HttpSession session) {
        Long userId = currentUserId(session);
        UserVO user = profileService.uploadAvatar(userId, file);
        session.setAttribute(AuthConstants.SESSION_USER, user);
        return Result.ok(user);
    }

    @DeleteMapping("/avatar")
    public Result<UserVO> deleteAvatar(HttpSession session) {
        Long userId = currentUserId(session);
        UserVO user = profileService.deleteAvatar(userId);
        session.setAttribute(AuthConstants.SESSION_USER, user);
        return Result.ok(user);
    }

    private Long currentUserId(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user.getId();
    }
}
