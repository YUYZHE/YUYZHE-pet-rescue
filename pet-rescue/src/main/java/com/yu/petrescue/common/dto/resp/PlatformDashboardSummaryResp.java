package com.yu.petrescue.common.dto.resp;

import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

/**
 * 平台工作台汇总数据。
 */
@Data
public class PlatformDashboardSummaryResp {

    private Long userTotal;

    private Long activeUserTotal;

    private Long organizationTotal;

    private Long activeOrganizationTotal;

    private Long pendingOrganizationApplicationTotal;

    private Long pendingAdoptionApplicationTotal;

    private Long pendingVolunteerApplicationTotal;

    private Long animalTotal;

    private Long availableAnimalTotal;

    private Long eventTotal;

    private Long donationCampaignTotal;

    private BigDecimal donationAmountTotal;

    private List<PlatformDashboardRecentItemResp> recentOrganizationApplications;

    private List<PlatformDashboardRecentItemResp> recentAdoptionApplications;

    private List<PlatformDashboardRecentItemResp> recentDonationRecords;

    private List<PlatformDashboardRecentItemResp> recentEvents;
}
