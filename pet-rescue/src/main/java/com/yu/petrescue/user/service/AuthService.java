package com.yu.petrescue.user.service;

import com.yu.petrescue.user.dto.req.AppCodeLoginReq;
import com.yu.petrescue.user.dto.req.AppBindAccountReq;
import com.yu.petrescue.user.dto.req.AppChangePasswordReq;
import com.yu.petrescue.user.dto.req.AppLogoutReq;
import com.yu.petrescue.user.dto.req.AppPasswordLoginReq;
import com.yu.petrescue.user.dto.req.AppRefreshTokenReq;
import com.yu.petrescue.user.dto.req.AppResetPasswordReq;
import com.yu.petrescue.user.dto.req.AppSendAuthCodeReq;
import com.yu.petrescue.user.dto.req.OrgPasswordLoginReq;
import com.yu.petrescue.user.dto.req.PlatformPasswordLoginReq;
import com.yu.petrescue.user.dto.resp.AppLoginResp;
import com.yu.petrescue.user.dto.resp.AppAuthTokenResp;
import com.yu.petrescue.user.dto.resp.AppSendAuthCodeResp;
import com.yu.petrescue.user.dto.resp.OrgLoginResp;
import com.yu.petrescue.user.dto.resp.PlatformLoginResp;

/**
 * 认证服务接口。
 *
 * <p>定义验证码发送、登录、令牌刷新、当前用户查询与退出登录等认证相关能力。</p>
 *
 * @author YU
 * @date 2026-04-22
 */
public interface AuthService {

    /**
     * 发送登录验证码。
     *
     * @param req      验证码发送请求参数
     * @param clientIp 客户端 IP 地址
     * @return 验证码发送结果（包含过期时间与重发间隔）
     */
    AppSendAuthCodeResp sendCode(AppSendAuthCodeReq req, String clientIp);

    /**
     * 使用验证码登录。
     *
     * @param req 验证码登录请求参数
     * @return 登录结果（访问令牌、刷新令牌及用户信息）
     */
    AppLoginResp loginByCode(AppCodeLoginReq req);

    /**
     * 使用密码登录。
     *
     * @param req 密码登录请求参数
     * @return 登录结果（访问令牌、刷新令牌及用户信息）
     */
    AppLoginResp loginByPassword(AppPasswordLoginReq req);

    /**
     * 机构端密码登录。
     *
     * @param req 机构端密码登录请求参数
     * @return 机构端登录结果
     */
    OrgLoginResp loginByOrgPassword(OrgPasswordLoginReq req);

    /**
     * 平台端密码登录。
     *
     * @param req 平台端密码登录请求参数
     * @return 平台端登录结果
     */
    PlatformLoginResp loginByPlatformPassword(PlatformPasswordLoginReq req);

    /**
     * 获取机构端当前登录用户信息。
     *
     * @return 机构端当前用户信息，含可管理机构列表
     */
    OrgLoginResp orgMe();

    /**
     * 获取平台端当前登录用户信息。
     *
     * @return 平台端当前用户信息
     */
    PlatformLoginResp platformMe();

    /**
     * 刷新访问令牌。
     *
     * @param req 刷新令牌请求参数
     * @return 新的访问令牌与刷新令牌信息
     */
    AppAuthTokenResp refreshToken(AppRefreshTokenReq req);

    /**
     * 获取当前登录用户信息。
     *
     * @return 当前用户登录态与权限信息
     */
    AppLoginResp me();

    /**
     * 绑定或换绑当前登录用户的手机号/邮箱。
     *
     * @param req 绑定请求
     * @return 最新登录态用户信息
     */
    AppLoginResp bindAccount(AppBindAccountReq req);

    /**
     * 设置或修改当前登录用户的密码。
     *
     * @param req 密码修改请求
     * @return 最新登录态用户信息
     */
    AppLoginResp changePassword(AppChangePasswordReq req);

    /**
     * 通过已验证手机号/邮箱重置密码。
     *
     * @param req 密码重置请求
     */
    void resetPassword(AppResetPasswordReq req);

    /**
     * 获取 RSA 公钥，用于前端密码加密传输。
     *
     * @return Base64 编码的 RSA 公钥
     */
    String getPublicKey();

    /**
     * 退出登录。
     *
     * @param req 退出登录请求参数
     */
    void logout(AppLogoutReq req);
}
