package com.yu.petrescue.organization.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.AppEventParticipantPageReq;
import com.yu.petrescue.organization.dto.resp.AppEventParticipantResp;
import com.yu.petrescue.organization.service.EventParticipantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端当前用户活动记录接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user/events")
public class AppUserEventController {

    private final EventParticipantService eventParticipantService;

    @GetMapping("/page")
    public ApiResponse<IPage<AppEventParticipantResp>> page(@Valid AppEventParticipantPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventParticipantService.pageCurrentUserEvents(userId, req));
    }
}
