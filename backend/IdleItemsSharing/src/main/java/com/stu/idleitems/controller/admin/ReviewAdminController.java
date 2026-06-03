package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.ReviewCaseDetailVO;
import com.stu.idleitems.dto.ReviewPendingVO;
import com.stu.idleitems.dto.ReviewRejectRequest;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ReviewAdminService;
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
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class ReviewAdminController {

    private final ReviewAdminService reviewAdminService;

    @GetMapping
    public Result<PageResult<ReviewPendingVO>> listCases(
            @RequestParam(required = false, defaultValue = "PENDING") String caseStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(reviewAdminService.listCases(caseStatus, page, size));
    }

    @GetMapping("/{caseId}")
    public Result<ReviewCaseDetailVO> getById(@PathVariable Long caseId) {
        return Result.ok(reviewAdminService.getCaseDetail(caseId));
    }

    @PostMapping("/{caseId}/approve")
    public Result<Void> approve(@PathVariable Long caseId, HttpSession session) {
        Long reviewerId = currentUserId(session);
        reviewAdminService.approve(caseId, reviewerId);
        return Result.ok();
    }

    @PostMapping("/{caseId}/reject")
    public Result<Void> reject(@PathVariable Long caseId,
                               @Valid @RequestBody ReviewRejectRequest request,
                               HttpSession session) {
        Long reviewerId = currentUserId(session);
        reviewAdminService.reject(caseId, reviewerId, request.getRejectReason());
        return Result.ok();
    }

    private Long currentUserId(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user.getId();
    }
}
