package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.AdminListingSummaryVO;
import com.stu.idleitems.dto.ListingDetailVO;
import com.stu.idleitems.dto.ListingForceOffShelfRequest;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ListingAdminService;
import com.stu.idleitems.service.ListingService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/listings")
@RequiredArgsConstructor
public class ListingAdminController {

    private final ListingAdminService listingAdminService;
    private final ListingService listingService;

    @GetMapping
    public Result<PageResult<AdminListingSummaryVO>> list(
            @RequestParam(required = false) String moderationStatus,
            @RequestParam(required = false) String tradeStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        requireAdmin(session);
        return Result.ok(listingAdminService.listListings(moderationStatus, tradeStatus, page, size));
    }

    @PostMapping("/{id}/force-off-shelf")
    public Result<ListingDetailVO> forceOffShelf(@PathVariable Long id,
                                                 @Valid @RequestBody ListingForceOffShelfRequest request,
                                                 HttpSession session) {
        UserVO admin = requireAdmin(session);
        return Result.ok(listingService.forceOffShelfByAdmin(id, admin.getId(), request.getReason()));
    }

    private UserVO requireAdmin(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        if (!AuthConstants.ROLE_ADMIN.equals(user.getRoleCode())) {
            throw new BusinessException(403, "需要管理员权限");
        }
        return user;
    }
}
