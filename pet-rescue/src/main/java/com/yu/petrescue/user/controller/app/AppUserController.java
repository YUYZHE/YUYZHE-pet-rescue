package com.yu.petrescue.user.controller.app;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.user.dto.req.AppUserProfileUpdateReq;
import com.yu.petrescue.user.dto.resp.AppUserCenterInfoResp;
import com.yu.petrescue.user.dto.resp.AppUserProfileResp;
import com.yu.petrescue.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端用户控制器
 * <p>
 * 提供用户个人中心、资料查看与修改等用户相关接口
 * </p>
 *
 * @author YU
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user")
public class AppUserController {

    private final UserService userService;

    /**
     * 获取用户中心信息
     * <p>
     * 返回当前登录用户的中心信息，包括统计数据、待办事项等汇总信息
     * </p>
     *
     * @return 用户中心信息响应
     */
    @GetMapping("/center")
    public ApiResponse<AppUserCenterInfoResp> getCenterInfo() {

        return ApiResponse.success(userService.getCenterInfo());
    }

    /**
     * 获取用户个人资料
     * <p>
     * 返回当前登录用户的详细个人资料，包括基本信息、头像、联系方式等
     * </p>
     *
     * @return 用户个人资料响应
     */
    @GetMapping("/profile")
    public ApiResponse<AppUserProfileResp> getProfile() {
        return ApiResponse.success(userService.getCurrentProfile());
    }

    /**
     * 更新用户个人资料
     * <p>
     * 修改当前登录用户的个人资料信息，包括昵称、头像、联系方式等
     * </p>
     *
     * @param req 包含待更新资料的请求对象
     * @return 更新后的用户资料响应
     */
    @PutMapping("/profile")
    public ApiResponse<AppUserProfileResp> updateProfile(@Valid @RequestBody AppUserProfileUpdateReq req) {
        return ApiResponse.success(userService.saveCurrentProfile(req));
    }
}
