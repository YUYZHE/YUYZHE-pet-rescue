package com.yu.petrescue.user.controller.platformadmin;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.user.dto.req.PlatformLogoutReq;
import com.yu.petrescue.user.dto.req.PlatformPasswordLoginReq;
import com.yu.petrescue.user.dto.req.PlatformRefreshTokenReq;
import com.yu.petrescue.user.dto.resp.AppAuthTokenResp;
import com.yu.petrescue.user.dto.resp.PlatformLoginResp;
import com.yu.petrescue.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台端认证控制器。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/platform-admin/auth")
public class PlatformAuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<PlatformLoginResp> login(@Valid @RequestBody PlatformPasswordLoginReq req) {
        return ApiResponse.success(authService.loginByPlatformPassword(req));
    }

    @PostMapping("/token/refresh")
    public ApiResponse<AppAuthTokenResp> refreshToken(@Valid @RequestBody PlatformRefreshTokenReq req) {
        return ApiResponse.success(authService.refreshToken(req));
    }

    @GetMapping("/me")
    public ApiResponse<PlatformLoginResp> me() {
        return ApiResponse.success(authService.platformMe());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody(required = false) PlatformLogoutReq req) {
        authService.logout(req == null ? new PlatformLogoutReq() : req);
        return ApiResponse.success(null);
    }

    @GetMapping("/public-key")
    public ApiResponse<String> publicKey() {
        return ApiResponse.success(authService.getPublicKey());
    }
}
