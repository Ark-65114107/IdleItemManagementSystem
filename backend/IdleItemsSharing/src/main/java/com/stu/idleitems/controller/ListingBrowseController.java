package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.PublicListingCardVO;
import com.stu.idleitems.dto.PublicListingDetailVO;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ListingBrowseService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/browse")
@RequiredArgsConstructor
public class ListingBrowseController {

    private final ListingBrowseService listingBrowseService;

    @GetMapping("/listings")
    public Result<PageResult<PublicListingCardVO>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long taxonomyId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false, defaultValue = ListingConstants.SORT_LATEST) String sort) {
        if (size > 50) {
            size = 50;
        }
        if (!ListingConstants.SORT_LATEST.equalsIgnoreCase(sort)
                && !ListingConstants.SORT_HOT.equalsIgnoreCase(sort)) {
            throw new BusinessException(400, "排序方式仅支持 latest 或 hot");
        }
        return Result.ok(listingBrowseService.search(keyword, taxonomyId, page, size, sort));
    }

    @GetMapping("/listings/{id}")
    public Result<PublicListingDetailVO> getDetail(@PathVariable Long id, HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        Long viewerId = user != null ? user.getId() : null;
        return Result.ok(listingBrowseService.getPublicDetail(id, viewerId));
    }
}
