package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.ListingContactVO;
import com.stu.idleitems.dto.MyParticipationOnListingVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.ParticipationCreateRequest;
import com.stu.idleitems.dto.ParticipationVO;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ParticipationService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/participations")
@RequiredArgsConstructor
public class ParticipationController {

    private final ParticipationService participationService;

    @PostMapping
    public Result<ParticipationVO> apply(@Valid @RequestBody ParticipationCreateRequest request,
                                         HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(participationService.apply(user.getId(), request));
    }

    @GetMapping("/mine")
    public Result<PageResult<ParticipationVO>> listMine(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(participationService.listMine(user.getId(), status, page, size));
    }

    @GetMapping("/listings/{listingId}")
    public Result<List<ParticipationVO>> listByListing(@PathVariable Long listingId, HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(participationService.listByListing(user.getId(), listingId));
    }

    @GetMapping("/listings/{listingId}/mine")
    public Result<MyParticipationOnListingVO> getMineOnListing(@PathVariable Long listingId, HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(participationService.getMineOnListing(user.getId(), listingId));
    }

    @GetMapping("/listings/{listingId}/contact")
    public Result<ListingContactVO> getContact(@PathVariable Long listingId, HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(participationService.getContact(user.getId(), listingId));
    }

    @GetMapping("/listings/{listingId}/pending-count")
    public Result<Map<String, Long>> pendingCount(@PathVariable Long listingId, HttpSession session) {
        UserVO user = requireUser(session);
        long count = participationService.countPendingByListing(user.getId(), listingId);
        return Result.ok(Map.of("count", count));
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        participationService.cancel(user.getId(), id);
        return Result.ok(null);
    }

    @PostMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        participationService.accept(user.getId(), id);
        return Result.ok(null);
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        participationService.reject(user.getId(), id);
        return Result.ok(null);
    }

    private UserVO requireUser(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
