package com.yu.petrescue.organization.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.resp.OrgDashboardSummaryResp;
import com.yu.petrescue.organization.service.OrganizationDashboardService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端工作台控制器。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/dashboard")
public class OrgAdminDashboardController {

    private final OrganizationDashboardService organizationDashboardService;

    /**
     * 查询当前机构的运营概览。
     */
    @GetMapping("/summary")
    public ApiResponse<OrgDashboardSummaryResp> summary(@RequestParam("organizationId") @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(organizationDashboardService.summary(operatorId, organizationId));
    }
}
