package com.yu.petrescue.donation.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.donation.dto.req.AppDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.AppDonationCreateReq;
import com.yu.petrescue.donation.dto.resp.AppDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.service.DonationCampaignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端捐赠项目接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/donation/campaigns")
public class AppDonationCampaignController {

    private final DonationCampaignService donationCampaignService;

    @GetMapping("/page")
    public ApiResponse<IPage<AppDonationCampaignResp>> page(@Valid @ModelAttribute AppDonationCampaignPageReq req) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return ApiResponse.success(donationCampaignService.appPage(userId, req));
    }

    @GetMapping("/{id}")
    public ApiResponse<AppDonationCampaignResp> detail(@PathVariable("id") Long id) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return ApiResponse.success(donationCampaignService.appDetail(userId, id));
    }

    @PostMapping("/{id}/donate")
    public ApiResponse<AppDonationRecordResp> donate(@PathVariable("id") Long id,
                                                     @Valid @RequestBody AppDonationCreateReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(donationCampaignService.appDonate(userId, id, req));
    }
}
