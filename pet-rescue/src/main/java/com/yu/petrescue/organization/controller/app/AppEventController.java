package com.yu.petrescue.organization.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.AppEventJoinReq;
import com.yu.petrescue.organization.dto.req.AppEventPageReq;
import com.yu.petrescue.organization.dto.resp.AppEventResp;
import com.yu.petrescue.organization.service.EventService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端公益活动接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/events")
public class AppEventController {

    private final EventService eventService;

    /**
     * 分页查询公益活动。
     */
    @GetMapping("/page")
    public ApiResponse<IPage<AppEventResp>> page(@Valid AppEventPageReq req) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return ApiResponse.success(eventService.appPage(userId, req));
    }

    /**
     * 查询公益活动详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<AppEventResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return ApiResponse.success(eventService.appDetail(userId, id));
    }

    /**
     * 当前用户报名公益活动。
     */
    @PostMapping("/{id}/join")
    public ApiResponse<AppEventResp> join(@PathVariable("id") @NotNull @Positive Long id,
                                          @Valid @RequestBody AppEventJoinReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.appJoin(userId, id, req));
    }
}
