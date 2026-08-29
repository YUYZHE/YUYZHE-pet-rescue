package com.yu.petrescue.config.auth;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "pet-rescue.auth")
public class AuthProperties {

    /**
     * Enable Tencent captcha verification before sending codes and password login.
     */
    private boolean captchaEnabled = true;

    /**
     * Development helper: return the generated code in the send-code response.
     */
    private boolean codeDebugEnabled = true;

    private long codeTtlSeconds = 300;

    private long codeSendIntervalSeconds = 60;

    private int codeMaxFailTimes = 5;

    private long refreshTokenTtlSeconds = 2_592_000;
}
