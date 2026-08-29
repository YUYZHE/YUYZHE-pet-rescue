package com.yu.petrescue.donation.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignSaveReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignStatusReq;
import com.yu.petrescue.donation.dto.req.OrgDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.OrgDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.OrgDonationRecordResp;
import com.yu.petrescue.donation.service.DonationCampaignService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端捐赠项目管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/donation/campaigns")
public class OrgAdminDonationCampaignController {

    private final DonationCampaignService donationCampaignService;

    @PostMapping("/page")
    public ApiResponse<IPage<OrgDonationCampaignResp>> page(@Valid @RequestBody OrgDonationCampaignPageReq req) {
        return ApiResponse.success(donationCampaignService.orgPage(StpUtil.getLoginIdAsLong(), req));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrgDonationCampaignResp> detail(@PathVariable("id") @NotNull @Positive Long id,
                                                       @RequestParam("organizationId") @NotNull @Positive Long organizationId) {
        return ApiResponse.success(donationCampaignService.orgDetail(StpUtil.getLoginIdAsLong(), id, organizationId));
    }

    @PostMapping
    public ApiResponse<OrgDonationCampaignResp> create(@Valid @RequestBody OrgDonationCampaignSaveReq req) {
        return ApiResponse.success(donationCampaignService.orgCreate(StpUtil.getLoginIdAsLong(), req));
    }

    @PutMapping("/{id}")
    public ApiResponse<OrgDonationCampaignResp> update(@PathVariable("id") @NotNull @Positive Long id,
                                                       @Valid @RequestBody OrgDonationCampaignSaveReq req) {
        return ApiResponse.success(donationCampaignService.orgUpdate(StpUtil.getLoginIdAsLong(), id, req));
    }

    @PostMapping("/{id}/status")
    public ApiResponse<OrgDonationCampaignResp> updateStatus(@PathVariable("id") @NotNull @Positive Long id,
                                                             @Valid @RequestBody OrgDonationCampaignStatusReq req) {
        return ApiResponse.success(donationCampaignService.orgUpdateStatus(StpUtil.getLoginIdAsLong(), id, req));
    }

    @PostMapping("/{id}/records/page")
    public ApiResponse<IPage<OrgDonationRecordResp>> records(@PathVariable("id") @NotNull @Positive Long id,
                                                             @Valid @RequestBody OrgDonationRecordPageReq req) {
        return ApiResponse.success(donationCampaignService.orgRecordPage(StpUtil.getLoginIdAsLong(), id, req));
    }
}
