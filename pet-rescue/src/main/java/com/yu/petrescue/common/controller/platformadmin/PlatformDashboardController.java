package com.yu.petrescue.common.controller.platformadmin;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.dto.resp.PlatformDashboardSummaryResp;
import com.yu.petrescue.common.service.PlatformDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台端工作台接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/platform-admin/dashboard")
public class PlatformDashboardController {

    private final PlatformDashboardService platformDashboardService;

    /**
     * 获取平台工作台汇总。
     */
    @GetMapping("/summary")
    public ApiResponse<PlatformDashboardSummaryResp> summary() {
        return ApiResponse.success(platformDashboardService.summary());
    }
}
