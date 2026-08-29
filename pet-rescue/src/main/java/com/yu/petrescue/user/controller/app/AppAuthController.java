package com.yu.petrescue.user.controller.app;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.util.WebRequestUtils;
import com.yu.petrescue.user.dto.req.AppBindAccountReq;
import com.yu.petrescue.user.dto.req.AppChangePasswordReq;
import com.yu.petrescue.user.dto.req.AppCodeLoginReq;
import com.yu.petrescue.user.dto.req.AppLogoutReq;
import com.yu.petrescue.user.dto.req.AppPasswordLoginReq;
import com.yu.petrescue.user.dto.req.AppRefreshTokenReq;
import com.yu.petrescue.user.dto.req.AppResetPasswordReq;
import com.yu.petrescue.user.dto.req.AppSendAuthCodeReq;
import com.yu.petrescue.user.dto.resp.AppLoginResp;
import com.yu.petrescue.user.dto.resp.AppAuthTokenResp;
import com.yu.petrescue.user.dto.resp.AppSendAuthCodeResp;
import com.yu.petrescue.user.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端认证控制器
 * <p>
 * 提供用户注册登录、令牌管理、账号绑定等认证相关接口
 * </p>
 *
 * @author YU
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/auth")
public class AppAuthController {

    private final AuthService authService;

    /**
     * 发送验证码
     * <p>
     * 将验证码发送至用户手机或邮箱，用于后续的验证码登录
     * </p>
     *
     * @param req     包含目标手机号或邮箱的请求对象
     * @param request HTTP请求对象，用于获取客户端IP
     * @return 发送结果响应
     */
    @PostMapping("/code/send")
    public ApiResponse<AppSendAuthCodeResp> sendCode(@Valid @RequestBody AppSendAuthCodeReq req,
                                                     HttpServletRequest request) {
        return ApiResponse.success(authService.sendCode(req, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 验证码登录
     * <p>
     * 使用手机号/邮箱和验证码进行登录验证，验证成功后返回用户信息和访问令牌
     * </p>
     *
     * @param req 包含登录凭证的请求对象
     * @return 登录结果响应，包含用户信息和认证令牌
     */
    @PostMapping("/login/code")
    public ApiResponse<AppLoginResp> loginByCode(@Valid @RequestBody AppCodeLoginReq req) {
        return ApiResponse.success(authService.loginByCode(req));
    }

    /**
     * 密码登录
     * <p>
     * 使用手机号/邮箱和密码进行登录验证，验证成功后返回用户信息和访问令牌
     * </p>
     *
     * @param req     包含账号密码的请求对象
     * @param request HTTP请求对象，用于获取客户端IP
     * @return 登录结果响应，包含用户信息和认证令牌
     */
    @PostMapping("/login/password")
    public ApiResponse<AppLoginResp> loginByPassword(@Valid @RequestBody AppPasswordLoginReq req,
                                                     HttpServletRequest request) {
        return ApiResponse.success(authService.loginByPassword(req));
    }

    /**
     * 刷新访问令牌
     * <p>
     * 使用刷新令牌获取新的访问令牌，维持用户登录状态
     * </p>
     *
     * @param req 包含刷新令牌的请求对象
     * @return 新的认证令牌响应
     */
    @PostMapping("/token/refresh")
    public ApiResponse<AppAuthTokenResp> refreshToken(@Valid @RequestBody AppRefreshTokenReq req) {
        return ApiResponse.success(authService.refreshToken(req));
    }

    /**
     * 获取当前登录用户信息
     * <p>
     * 返回当前认证用户的详细信息，包括基本信息、角色等
     * </p>
     *
     * @return 当前用户信息响应
     */
    @GetMapping("/me")
    public ApiResponse<AppLoginResp> me() {
        return ApiResponse.success(authService.me());
    }

    /**
     * 绑定第三方账号
     * <p>
     * 将第三方平台账号（如微信）与当前登录用户进行绑定
     * </p>
     *
     * @param req 包含绑定信息的请求对象
     * @return 绑定结果响应
     */
    @PostMapping("/account/bind")
    public ApiResponse<AppLoginResp> bindAccount(@Valid @RequestBody AppBindAccountReq req) {
        return ApiResponse.success(authService.bindAccount(req));
    }

    /**
     * 修改密码
     * <p>
     * 已登录用户修改自身账号密码，需提供原密码和新密码进行验证
     * </p>
     *
     * @param req 包含原密码和新密码的请求对象
     * @return 修改结果响应
     */
    @PostMapping("/password/change")
    public ApiResponse<AppLoginResp> changePassword(@Valid @RequestBody AppChangePasswordReq req) {
        return ApiResponse.success(authService.changePassword(req));
    }

    /**
     * 重置密码
     * <p>
     * 通过验证码验证后重置账号密码，常用于忘记密码场景
     * </p>
     *
     * @param req 包含验证码和新密码的请求对象
     * @return 重置结果响应
     */
    @PostMapping("/password/reset")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody AppResetPasswordReq req) {
        authService.resetPassword(req);
        return ApiResponse.success(null);
    }

    /**
     * 获取 RSA 公钥
     * <p>
     * 前端使用此公钥加密密码后提交登录，防止密码明文传输。
     * 密钥对在服务启动时自动生成，重启后公钥会变化。
     * </p>
     *
     * @return Base64 编码的 RSA 公钥
     */
    @GetMapping("/public-key")
    public ApiResponse<String> publicKey() {
        return ApiResponse.success(authService.getPublicKey());
    }

    /**
     * 用户登出
     * <p>
     * 清除当前用户的登录状态，使访问令牌和刷新令牌失效
     * </p>
     *
     * @param req 登出请求对象，可选参数
     * @return 登出结果响应
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody(required = false) AppLogoutReq req) {
        authService.logout(req == null ? new AppLogoutReq() : req);
        return ApiResponse.success(null);
    }
}
