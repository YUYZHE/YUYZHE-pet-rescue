package com.yu.petrescue.volunteer.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerApplyReq;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerOrganizationQueryReq;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerCenterResp;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerOrganizationResp;
import com.yu.petrescue.volunteer.service.VolunteerService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端用户志愿者控制器
 * <p>
 * 提供当前登录用户的志愿者中心数据查询、可申请机构列表获取、
 * 志愿者申请提交等用户端志愿者相关接口。
 * </p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user/volunteer")
public class AppUserVolunteerController {

    private final VolunteerService volunteerService;

    /**
     * 获取用户志愿者中心数据
     * <p>
     * 返回当前登录用户的志愿者中心汇总数据，包括：
     * 志愿者身份标识、累计服务时长、成员关系列表、申请记录列表。
     * </p>
     *
     * @return 志愿者中心数据响应
     */
    @GetMapping("/center")
    public ApiResponse<AppVolunteerCenterResp> center() {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.getCenterData(userId));
    }

    /**
     * 获取可申请机构列表
     * <p>
     * 返回所有状态正常的机构列表，并标记当前用户在各机构的
     * 成员关系状态、申请状态、是否可申请等信息。
     * </p>
     *
     * @return 可申请机构列表响应
     */
    @GetMapping("/organizations")
    public ApiResponse<List<AppVolunteerOrganizationResp>> organizations(@Valid AppVolunteerOrganizationQueryReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.getOrganizations(userId, req));
    }

    /**
     * 提交志愿者申请
     * <p>
     * 用户向指定机构提交志愿者申请，申请理由长度需在5-200字符之间。
     * 系统会校验机构有效性、重复申请等条件。
     * </p>
     *
     * @param req 志愿者申请请求
     * @return 新创建申请的ID
     */
    @PostMapping("/apply")
    public ApiResponse<Long> apply(@Valid @RequestBody AppVolunteerApplyReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.apply(userId, req));
    }
}
