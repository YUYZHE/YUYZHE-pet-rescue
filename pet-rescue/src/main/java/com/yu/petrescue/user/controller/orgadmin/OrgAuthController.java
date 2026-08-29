package com.yu.petrescue.user.controller.orgadmin;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.user.dto.req.OrgLogoutReq;
import com.yu.petrescue.user.dto.req.OrgPasswordLoginReq;
import com.yu.petrescue.user.dto.req.OrgRefreshTokenReq;
import com.yu.petrescue.user.dto.resp.AppAuthTokenResp;
import com.yu.petrescue.user.dto.resp.OrgLoginResp;
import com.yu.petrescue.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端认证控制器。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/auth")
public class OrgAuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<OrgLoginResp> login(@Valid @RequestBody OrgPasswordLoginReq req) {
        return ApiResponse.success(authService.loginByOrgPassword(req));
    }

    @PostMapping("/token/refresh")
    public ApiResponse<AppAuthTokenResp> refreshToken(@Valid @RequestBody OrgRefreshTokenReq req) {
        return ApiResponse.success(authService.refreshToken(req));
    }

    @GetMapping("/me")
    public ApiResponse<OrgLoginResp> me() {
        return ApiResponse.success(authService.orgMe());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody(required = false) OrgLogoutReq req) {
        authService.logout(req == null ? new OrgLogoutReq() : req);
        return ApiResponse.success(null);
    }

    @GetMapping("/public-key")
    public ApiResponse<String> publicKey() {
        return ApiResponse.success(authService.getPublicKey());
    }
}
