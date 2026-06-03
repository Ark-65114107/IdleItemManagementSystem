package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.ListingCreateRequest;
import com.stu.idleitems.dto.ListingDetailVO;
import com.stu.idleitems.dto.ListingSummaryVO;
import com.stu.idleitems.dto.ListingUpdateRequest;
import com.stu.idleitems.dto.ListingWithdrawRequest;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ListingAttachmentService;
import com.stu.idleitems.service.ListingService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;
    private final ListingAttachmentService listingAttachmentService;

    @PostMapping
    public Result<ListingDetailVO> create(@RequestPart("data") @Valid ListingCreateRequest request,
                                          @RequestPart("files") MultipartFile[] files,
                                          HttpSession session) {
        UserVO user = requireUser(session);
        List<MultipartFile> fileList = files == null ? List.of() : Arrays.stream(files).toList();
        return Result.ok(listingService.create(user.getId(), request, fileList));
    }

    @GetMapping("/mine")
    public Result<PageResult<ListingSummaryVO>> listMine(
            @RequestParam(required = false) String moderationStatus,
            @RequestParam(required = false) String tradeStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(listingService.listMine(user.getId(), moderationStatus, tradeStatus, page, size));
    }

    @GetMapping("/{id}")
    public Result<ListingDetailVO> getById(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        boolean isAdmin = AuthConstants.ROLE_ADMIN.equals(user.getRoleCode());
        return Result.ok(listingService.getDetail(id, user.getId(), isAdmin));
    }

    @PutMapping("/{id}")
    public Result<ListingDetailVO> update(@PathVariable Long id,
                                          @Valid @RequestBody ListingUpdateRequest request,
                                          HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(listingService.update(id, user.getId(), request));
    }

    @PostMapping("/{id}/resubmit")
    public Result<ListingDetailVO> resubmit(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(listingService.resubmit(id, user.getId()));
    }

    @PostMapping("/{id}/withdraw")
    public Result<ListingDetailVO> withdraw(@PathVariable Long id,
                                            @RequestBody(required = false) ListingWithdrawRequest request,
                                            HttpSession session) {
        UserVO user = requireUser(session);
        String reason = request != null ? request.getReason() : null;
        return Result.ok(listingService.withdrawByOwner(id, user.getId(), reason));
    }

    @PostMapping("/{id}/attachments")
    public Result<ListingDetailVO> addAttachment(@PathVariable Long id,
                                                 @RequestParam("file") MultipartFile file,
                                                 HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(listingAttachmentService.add(id, user.getId(), file));
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    public Result<ListingDetailVO> deleteAttachment(@PathVariable Long id,
                                                    @PathVariable Long attachmentId,
                                                    HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(listingAttachmentService.remove(id, attachmentId, user.getId()));
    }

    private UserVO requireUser(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }

}
