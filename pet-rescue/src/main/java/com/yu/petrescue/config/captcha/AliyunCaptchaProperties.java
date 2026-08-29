package com.yu.petrescue.config.captcha;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aliyun.captcha")
@Data
public class AliyunCaptchaProperties {
    /**
     * 验证码场景 ID
     */
    private String sceneId;

    /**
     * 阿里云账号的 AccessKey ID
     */
    private String accessKeyId;

    /**
     * 阿里云账号的 AccessKey Secret
     */
    private String accessKeySecret;
}
