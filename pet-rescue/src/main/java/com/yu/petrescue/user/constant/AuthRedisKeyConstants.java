package com.yu.petrescue.user.constant;

/**
 * 认证模块 Redis Key 前缀。
 */
public final class AuthRedisKeyConstants {

    public static final String CODE_PREFIX = "auth:code:";
    public static final String CODE_FAIL_PREFIX = "auth:code:fail:";
    public static final String CODE_INTERVAL_PREFIX = "auth:code:interval:";
    public static final String CODE_IP_LIMIT_PREFIX = "auth:code:limit:ip:";
    public static final String REFRESH_TOKEN_PREFIX = "auth:refresh:";
    public static final String REFRESH_TOKEN_LOCK_PREFIX = "auth:refresh:lock:";

    private AuthRedisKeyConstants() {
    }
}
