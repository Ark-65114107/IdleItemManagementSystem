package com.stu.idleitems.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdminStatsTrendsVO {

    private List<DailyTrendPointVO> listingCreated;
    private List<DailyTrendPointVO> activeUsers;
    private List<DailyTrendPointVO> applications;
}
