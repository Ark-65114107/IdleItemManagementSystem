package com.stu.idleitems.dto;

import lombok.Data;

@Data
public class AdminStatsOverviewVO {

    private long totalUsers;
    private long totalListings;
    private long pendingReviewCount;
    private long completedShareCount;
    private long totalParticipations;
    private long pendingParticipationCount;
    private long activeUsersLast7Days;
}
