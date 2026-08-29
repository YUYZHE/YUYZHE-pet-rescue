package com.yu.petrescue.adoption.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.adoption.dto.req.AppCommunityCheckinPageReq;
import com.yu.petrescue.adoption.dto.resp.AppCommunityCheckinResp;
import com.yu.petrescue.adoption.service.AdoptionCheckinService;
import com.yu.petrescue.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App动态页接口。
 */
@Validated
@RestController
@RequestMapping("/app/community")
@RequiredArgsConstructor
public class AppCommunityController {

    private final AdoptionCheckinService adoptionCheckinService;

    /**
     * 公开回访动态。
     */
    @GetMapping("/checkins/page")
    public ApiResponse<IPage<AppCommunityCheckinResp>> pageCheckins(@Valid @ModelAttribute AppCommunityCheckinPageReq req) {
        return ApiResponse.success(adoptionCheckinService.appCommunityPage(req));
    }

    /**
     * 公开回访详情。
     */
    @GetMapping("/checkins/{id}")
    public ApiResponse<AppCommunityCheckinResp> checkinDetail(@PathVariable("id") Long id) {
        return ApiResponse.success(adoptionCheckinService.appCommunityDetail(id));
    }
}
