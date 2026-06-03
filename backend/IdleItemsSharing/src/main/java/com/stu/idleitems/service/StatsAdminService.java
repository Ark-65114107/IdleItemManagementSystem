package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.common.ParticipationConstants;
import com.stu.idleitems.dto.AdminStatsOverviewVO;
import com.stu.idleitems.dto.AdminStatsTrendsVO;
import com.stu.idleitems.dto.DailyTrendPointVO;
import com.stu.idleitems.dto.TaxonomyHeatItemVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareParticipation;
import com.stu.idleitems.entity.ShareReviewCase;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareEventTrackMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareParticipationMapper;
import com.stu.idleitems.mapper.ShareReviewCaseMapper;
import com.stu.idleitems.mapper.StatsAdminMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsAdminService {

    private final ShareAccountMapper shareAccountMapper;
    private final ShareListingMapper shareListingMapper;
    private final ShareReviewCaseMapper shareReviewCaseMapper;
    private final ShareParticipationMapper shareParticipationMapper;
    private final ShareEventTrackMapper shareEventTrackMapper;
    private final StatsAdminMapper statsAdminMapper;

    public AdminStatsOverviewVO getOverview() {
        AdminStatsOverviewVO vo = new AdminStatsOverviewVO();
        vo.setTotalUsers(countUsers());
        vo.setTotalListings(countListings());
        vo.setPendingReviewCount(countPendingReviews());
        vo.setCompletedShareCount(countCompletedShares());
        vo.setTotalParticipations(countParticipations());
        vo.setPendingParticipationCount(countPendingParticipations());
        vo.setActiveUsersLast7Days(countActiveUsersLast7Days());
        return vo;
    }

    public List<TaxonomyHeatItemVO> getTaxonomyHeat(int limit) {
        if (limit <= 0) {
            limit = 10;
        }
        if (limit > 50) {
            limit = 50;
        }
        List<Map<String, Object>> rows = statsAdminMapper.selectTaxonomyHeat(limit);
        List<TaxonomyHeatItemVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            TaxonomyHeatItemVO item = new TaxonomyHeatItemVO();
            item.setTaxonomyId(toLong(row.get("taxonomyId")));
            item.setTaxonomyName(toString(row.get("taxonomyName")));
            item.setListingCount(toLong(row.get("listingCount")));
            result.add(item);
        }
        return result;
    }

    public AdminStatsTrendsVO getTrends(int days) {
        if (days <= 0) {
            days = 7;
        }
        if (days > 30) {
            days = 30;
        }
        LocalDateTime since = LocalDate.now().atStartOfDay().minusDays(days - 1L);
        List<String> dateKeys = buildDateKeys(days);

        AdminStatsTrendsVO vo = new AdminStatsTrendsVO();
        vo.setListingCreated(mergeTrend(dateKeys, statsAdminMapper.countListingsByDay(since), "dayKey", "cnt"));
        vo.setActiveUsers(mergeTrend(dateKeys, shareEventTrackMapper.countActiveUsersByDay(since), "dayKey", "cnt"));
        vo.setApplications(mergeTrend(dateKeys, statsAdminMapper.countApplicationsByDay(since), "dayKey", "cnt"));
        return vo;
    }

    private long countUsers() {
        Long count = shareAccountMapper.selectCount(new LambdaQueryWrapper<ShareAccount>()
                .eq(ShareAccount::getIsDeleted, 0)
                .ne(ShareAccount::getRoleCode, AuthConstants.ROLE_ADMIN));
        return count == null ? 0 : count;
    }

    private long countListings() {
        Long count = shareListingMapper.selectCount(new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getIsDeleted, 0));
        return count == null ? 0 : count;
    }

    private long countPendingReviews() {
        Long count = shareReviewCaseMapper.selectCount(new LambdaQueryWrapper<ShareReviewCase>()
                .eq(ShareReviewCase::getCaseStatus, ListingConstants.CASE_PENDING));
        return count == null ? 0 : count;
    }

    private long countCompletedShares() {
        Long count = shareListingMapper.selectCount(new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getIsDeleted, 0)
                .eq(ShareListing::getTradeStatus, ListingConstants.TRADE_COMPLETED));
        return count == null ? 0 : count;
    }

    private long countParticipations() {
        Long count = shareParticipationMapper.selectCount(null);
        return count == null ? 0 : count;
    }

    private long countPendingParticipations() {
        Long count = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING));
        return count == null ? 0 : count;
    }

    private long countActiveUsersLast7Days() {
        LocalDateTime since = LocalDate.now().atStartOfDay().minusDays(6);
        Long count = shareEventTrackMapper.countActiveUsersSince(since);
        return count == null ? 0 : count;
    }

    private List<String> buildDateKeys(int days) {
        List<String> keys = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            keys.add(today.minusDays(i).toString());
        }
        return keys;
    }

    private List<DailyTrendPointVO> mergeTrend(List<String> dateKeys, List<Map<String, Object>> rows,
                                             String dayField, String countField) {
        Map<String, Long> map = new HashMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String day = normalizeDayKey(row.get(dayField));
                if (day != null) {
                    map.put(day, toLong(row.get(countField)));
                }
            }
        }
        List<DailyTrendPointVO> result = new ArrayList<>();
        for (String date : dateKeys) {
            DailyTrendPointVO point = new DailyTrendPointVO();
            point.setDate(date);
            point.setCount(map.getOrDefault(date, 0L));
            result.add(point);
        }
        return result;
    }

    private String normalizeDayKey(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate.toString();
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate().toString();
        }
        return value.toString();
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private String toString(Object value) {
        return value == null ? null : value.toString();
    }
}
