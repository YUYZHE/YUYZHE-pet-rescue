package com.yu.petrescue.common.service;

import com.yu.petrescue.common.dto.resp.PlatformDashboardSummaryResp;

/**
 * 平台工作台服务。
 */
public interface PlatformDashboardService {

    /**
     * 查询平台端汇总数据。
     */
    PlatformDashboardSummaryResp summary();
}
