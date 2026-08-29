package com.yu.petrescue.user.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 用户与认证模块错误码。
 *
 * <p>编号段 1000-1099 预留给 user/auth 模块。</p>
 */
public interface UserErrorCodeConstants {

    ErrorCode AUTH_ACCOUNT_TYPE_INVALID = new ErrorCode(1000, "账号类型不正确");
    ErrorCode AUTH_ACCOUNT_FORMAT_INVALID = new ErrorCode(1001, "账号格式不正确");
    ErrorCode AUTH_CODE_SCENE_INVALID = new ErrorCode(1002, "验证码场景不正确");
    ErrorCode AUTH_CAPTCHA_FAILED = new ErrorCode(1003, "安全验证未通过");
    ErrorCode AUTH_CODE_EXPIRED = new ErrorCode(1004, "验证码已过期，请重新获取");
    ErrorCode AUTH_CODE_INVALID = new ErrorCode(1005, "验证码不正确");
    ErrorCode AUTH_BAD_CREDENTIALS = new ErrorCode(1006, "账号或密码错误");
    ErrorCode AUTH_REFRESH_TOKEN_INVALID = new ErrorCode(1007, "刷新令牌无效，请重新登录");
    ErrorCode AUTH_DEFAULT_ROLE_MISSING = new ErrorCode(1008, "默认用户角色未配置");
    ErrorCode USER_STATUS_NOT_ACTIVE = new ErrorCode(1009, "账号状态不可用");
    ErrorCode AUTH_REFRESH_TOKEN_EXPIRED = new ErrorCode(1010, "刷新令牌已过期，请重新登录");
    ErrorCode AUTH_REFRESH_TOKEN_REUSED = new ErrorCode(1011, "刷新令牌已失效，请重新登录");
    ErrorCode AUTH_REFRESH_TOKEN_DEVICE_MISMATCH = new ErrorCode(1012, "刷新令牌设备不匹配，请重新登录");
    ErrorCode AUTH_REFRESH_TOKEN_MALFORMED = new ErrorCode(1013, "刷新令牌状态异常，请重新登录");
    ErrorCode AUTH_REFRESH_TOKEN_CONCURRENT = new ErrorCode(1014, "刷新令牌正在处理中，请稍后重试");
    ErrorCode USER_NICKNAME_DUPLICATED = new ErrorCode(1015, "昵称已被使用，请换一个");
    ErrorCode USER_PHONE_DUPLICATED = new ErrorCode(1016, "手机号已被其他账号绑定");
    ErrorCode USER_EMAIL_DUPLICATED = new ErrorCode(1017, "邮箱已被其他账号绑定");
    ErrorCode AUTH_VERIFICATION_ACCOUNT_MISMATCH = new ErrorCode(1018, "验证账号与当前账号不匹配");
    ErrorCode AUTH_OLD_PASSWORD_REQUIRED = new ErrorCode(1019, "请输入当前登录密码");
    ErrorCode AUTH_VERIFICATION_CODE_REQUIRED = new ErrorCode(1020, "请先获取并输入验证码");
    ErrorCode AUTH_RESET_ACCOUNT_NOT_VERIFIED = new ErrorCode(1021, "账号未注册或未完成验证");
    ErrorCode AUTH_PASSWORD_NOT_SET = new ErrorCode(1022, "当前账号尚未设置登录密码，请联系平台管理员");
    ErrorCode AUTH_ORG_ROLE_REQUIRED = new ErrorCode(1023, "当前账号未开通机构后台权限，请联系平台管理员");
    ErrorCode AUTH_ORG_BINDING_MISSING = new ErrorCode(1024, "当前账号未绑定可管理机构，请联系平台管理员");
    ErrorCode AUTH_PLATFORM_ROLE_REQUIRED = new ErrorCode(1025, "当前账号未开通平台管理权限，请联系平台管理员");
}
