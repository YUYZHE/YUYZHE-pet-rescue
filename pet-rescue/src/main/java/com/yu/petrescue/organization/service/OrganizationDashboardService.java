package com.yu.petrescue.organization.service;

import com.yu.petrescue.organization.dto.resp.OrgDashboardSummaryResp;

/**
 * 机构端工作台服务。
 */
public interface OrganizationDashboardService {

    /**
     * 查询机构端工作台汇总数据。
     */
    OrgDashboardSummaryResp summary(Long operatorId, Long organizationId);
}
