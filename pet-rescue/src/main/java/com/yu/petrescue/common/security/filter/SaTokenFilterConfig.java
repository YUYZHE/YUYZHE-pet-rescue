package com.yu.petrescue.common.security.filter;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.filter.SaServletFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONUtil;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.exception.ErrorCode;
import com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.yu.petrescue.user.constant.RoleConstants.ORG_ADMIN;
import static com.yu.petrescue.user.constant.RoleConstants.PLATFORM_ADMIN;

/**
 * Sa-Token 全局过滤器配置。
 */
@Slf4j
@Configuration
public class SaTokenFilterConfig {

    @Value("${security.auth.permit-all:false}")
    private boolean permitAll;

    @Bean
    public SaServletFilter getSaServletFilter() {
        return new SaServletFilter()
                .addInclude("/**")
                .addExclude("/favicon.ico", "/error", "/actuator/health",
                        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                .setAuth(obj -> {
                    if (permitAll) {
                        return; // 开发阶段放行全部接口
                    }
                    SaRouter.match("/**").notMatchMethod("OPTIONS").check(r -> {
                        SaRouter.match("/**")
                                .notMatch("/app/auth/code/send",
                                        "/app/auth/login/code",
                                        "/app/auth/login/password",
                                        "/app/auth/token/refresh",
                                        "/app/auth/public-key",
                                        "/org-admin/auth/login",
                                        "/org-admin/auth/token/refresh",
                                        "/org-admin/auth/public-key",
                                        "/platform-admin/auth/login",
                                        "/platform-admin/auth/token/refresh",
                                        "/platform-admin/auth/public-key",
                                        "/app/public/**",
                                        "/api/app/auth/code/send",
                                        "/api/app/auth/login/code",
                                        "/api/app/auth/login/password",
                                        "/api/app/auth/token/refresh",
                                        "/api/app/auth/public-key",
                                        "/api/org-admin/auth/login",
                                        "/api/org-admin/auth/token/refresh",
                                        "/api/org-admin/auth/public-key",
                                        "/api/platform-admin/auth/login",
                                        "/api/platform-admin/auth/token/refresh",
                                        "/api/platform-admin/auth/public-key",
                                        "/api/app/public/**")
                                .check(StpUtil::checkLogin);

                        SaRouter.match("/platform-admin/**", "/api/platform-admin/**")
                                .notMatch("/platform-admin/auth/login",
                                        "/platform-admin/auth/token/refresh",
                                        "/platform-admin/auth/public-key",
                                        "/api/platform-admin/auth/login",
                                        "/api/platform-admin/auth/token/refresh",
                                        "/api/platform-admin/auth/public-key")
                                .check(() -> StpUtil.checkRole(PLATFORM_ADMIN));
                        SaRouter.match("/org-admin/**", "/api/org-admin/**")
                                .notMatch("/org-admin/auth/login", "/api/org-admin/auth/login")
                                .check(() -> StpUtil.checkRole(ORG_ADMIN));
                    });
                })
                .setError(e -> {
                    log.warn("Sa-Token 鉴权失败：{}", e.getMessage());
                    ErrorCode errorCode = e instanceof NotPermissionException || e instanceof NotRoleException
                            ? GlobalErrorCodeConstants.FORBIDDEN
                            : GlobalErrorCodeConstants.UNAUTHORIZED;
                    return JSONUtil.toJsonStr(ApiResponse.error(errorCode));
                })
                .setBeforeAuth(r -> SaHolder.getResponse()
                        .setServer("pet-rescue-server")
                        .setHeader("Content-Type", "application/json;charset=UTF-8")
                        .setHeader("X-Frame-Options", "SAMEORIGIN")
                        .setHeader("X-XSS-Protection", "1; mode=block")
                        .setHeader("X-Content-Type-Options", "nosniff")
                        .setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
                        .setHeader("Content-Security-Policy", "default-src 'self'"));
    }
}
