package com.yu.petrescue.adoption.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.adoption.dto.req.AppAdoptionAgreementSignReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionApplyReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionCheckinReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionRecordPageReq;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionActiveResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionApplyResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionRecordResp;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mobile endpoints for the current user's adoption workflow.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user/adoptions")
public class AppUserAdoptionController {

    private final AdoptionApplicationService adoptionApplicationService;

    @PostMapping("/apply")
    public ApiResponse<AppAdoptionApplyResp> apply(@Valid @RequestBody AppAdoptionApplyReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.apply(userId, req));
    }

    @GetMapping("/page")
    public ApiResponse<IPage<AppAdoptionRecordResp>> page(@Valid AppAdoptionRecordPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.page(userId, req));
    }

    @GetMapping("/active")
    public ApiResponse<AppAdoptionActiveResp> active(@RequestParam Long animalId) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.activeByAnimal(userId, animalId));
    }

    @GetMapping("/{id}")
    public ApiResponse<AppAdoptionDetailResp> detail(@PathVariable("id") Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.detail(userId, id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<AppAdoptionDetailResp> cancel(@PathVariable("id") Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.cancel(userId, id));
    }

    @PostMapping("/{id}/checkins")
    public ApiResponse<AppAdoptionDetailResp> createCheckin(@PathVariable("id") Long id,
                                                            @Valid @RequestBody AppAdoptionCheckinReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.createCheckin(userId, id, req));
    }

    @PostMapping("/{id}/agreement/sign")
    public ApiResponse<AppAdoptionDetailResp> signAgreement(@PathVariable("id") Long id,
                                                            @Valid @RequestBody AppAdoptionAgreementSignReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.signAgreement(userId, id, req));
    }
}
