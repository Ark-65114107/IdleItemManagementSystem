package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.AccountStateRequest;
import com.stu.idleitems.dto.AdminPasswordResetRequest;
import com.stu.idleitems.dto.AdminUserCreateRequest;
import com.stu.idleitems.dto.AdminUserUpdateRequest;
import com.stu.idleitems.dto.AdminUserVO;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.AccountAdminService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AccountAdminController {

    private final AccountAdminService accountAdminService;

    @GetMapping
    public Result<List<AdminUserVO>> listAll(@RequestParam(defaultValue = "false") boolean includeDeleted) {
        return Result.ok(accountAdminService.listAll(includeDeleted));
    }

    @GetMapping("/{id}")
    public Result<AdminUserVO> getById(@PathVariable Long id) {
        return Result.ok(accountAdminService.getById(id));
    }

    @PostMapping
    public Result<AdminUserVO> create(@Valid @RequestBody AdminUserCreateRequest request) {
        return Result.ok(accountAdminService.create(request));
    }

    @PutMapping("/{id}")
    public Result<AdminUserVO> update(@PathVariable Long id,
                                      @Valid @RequestBody AdminUserUpdateRequest request,
                                      HttpSession session) {
        Long operatorId = currentUserId(session);
        return Result.ok(accountAdminService.update(id, request, operatorId));
    }

    @PatchMapping("/{id}/status")
    public Result<AdminUserVO> updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody AccountStateRequest request,
                                            HttpSession session) {
        Long operatorId = currentUserId(session);
        return Result.ok(accountAdminService.updateAccountState(id, request.getAccountState(), operatorId));
    }

    @PatchMapping("/{id}/password")
    public Result<AdminUserVO> resetPassword(@PathVariable Long id,
                                             @Valid @RequestBody AdminPasswordResetRequest request,
                                             HttpSession session) {
        Long operatorId = currentUserId(session);
        return Result.ok(accountAdminService.resetPassword(id, request, operatorId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpSession session) {
        Long operatorId = currentUserId(session);
        accountAdminService.deleteLogical(id, operatorId);
        return Result.ok();
    }

    @PostMapping("/{id}/avatar")
    public Result<AdminUserVO> uploadAvatar(@PathVariable Long id,
                                          @RequestParam("file") MultipartFile file,
                                          HttpSession session) {
        AdminUserVO vo = accountAdminService.uploadAvatar(id, file);
        refreshSessionIfSelf(session, vo);
        return Result.ok(vo);
    }

    @DeleteMapping("/{id}/avatar")
    public Result<AdminUserVO> deleteAvatar(@PathVariable Long id, HttpSession session) {
        AdminUserVO vo = accountAdminService.deleteAvatar(id);
        refreshSessionIfSelf(session, vo);
        return Result.ok(vo);
    }

    private void refreshSessionIfSelf(HttpSession session, AdminUserVO vo) {
        UserVO current = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (current != null && current.getId().equals(vo.getId())) {
            UserVO fresh = new UserVO();
            fresh.setId(vo.getId());
            fresh.setLoginName(vo.getLoginName());
            fresh.setDisplayName(vo.getDisplayName());
            fresh.setPhone(vo.getPhone());
            fresh.setEmail(vo.getEmail());
            fresh.setRoleCode(vo.getRoleCode());
            fresh.setAccountState(vo.getAccountState());
            fresh.setAvatarUri(vo.getAvatarUri());
            fresh.setDisplayAvatarUri(vo.getDisplayAvatarUri());
            session.setAttribute(AuthConstants.SESSION_USER, fresh);
        }
    }

    private Long currentUserId(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        return user.getId();
    }
}
