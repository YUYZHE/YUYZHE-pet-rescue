package com.yu.petrescue.user.constant;

/**
 * 认证模块业务常量。
 */
public final class AuthConstants {

    public static final String ACCOUNT_TYPE_PHONE = "phone";
    public static final String ACCOUNT_TYPE_EMAIL = "email";
    public static final String SCENE_LOGIN = "login";
    public static final String SCENE_BIND = "bind";
    public static final String SCENE_PASSWORD = "password";
    public static final String SCENE_RESET_PASSWORD = "reset_password";
    public static final String CLIENT_TYPE_APP = "APP";
    public static final String TOKEN_NAME = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer";
    public static final String REGISTER_SOURCE_APP_CODE = "APP_CODE";
    public static final String PASSWORD_PLACEHOLDER_PREFIX = "NO_PASSWORD:";
    public static final int USER_STATUS_ACTIVE = 1;
    public static final int FLAG_NO = 0;
    public static final int FLAG_YES = 1;

    private AuthConstants() {
    }
}
