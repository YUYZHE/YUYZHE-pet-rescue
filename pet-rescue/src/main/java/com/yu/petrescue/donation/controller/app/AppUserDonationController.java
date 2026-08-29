package com.yu.petrescue.donation.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.donation.dto.req.AppDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.service.DonationRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端当前用户捐赠记录接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user/donations")
public class AppUserDonationController {

    private final DonationRecordService donationRecordService;

    @GetMapping("/page")
    public ApiResponse<IPage<AppDonationRecordResp>> page(@Valid AppDonationRecordPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(donationRecordService.pageCurrentUserDonations(userId, req));
    }
}
