package com.stu.idleitems.controller.admin;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.AdminStatsOverviewVO;
import com.stu.idleitems.dto.AdminStatsTrendsVO;
import com.stu.idleitems.dto.TaxonomyHeatItemVO;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.StatsAdminService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class StatsAdminController {

    private final StatsAdminService statsAdminService;

    @GetMapping("/overview")
    public Result<AdminStatsOverviewVO> overview(HttpSession session) {
        requireAdmin(session);
        return Result.ok(statsAdminService.getOverview());
    }

    @GetMapping("/taxonomy-heat")
    public Result<List<TaxonomyHeatItemVO>> taxonomyHeat(
            @RequestParam(defaultValue = "10") int limit,
            HttpSession session) {
        requireAdmin(session);
        return Result.ok(statsAdminService.getTaxonomyHeat(limit));
    }

    @GetMapping("/trends")
    public Result<AdminStatsTrendsVO> trends(
            @RequestParam(defaultValue = "7") int days,
            HttpSession session) {
        requireAdmin(session);
        return Result.ok(statsAdminService.getTrends(days));
    }

    private void requireAdmin(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        if (!AuthConstants.ROLE_ADMIN.equals(user.getRoleCode())) {
            throw new BusinessException(403, "需要管理员权限");
        }
    }
}
