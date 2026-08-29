package com.yu.petrescue.common.util.captcha;

import com.aliyun.captcha20230305.Client;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import com.aliyun.teaopenapi.models.Config;
import com.yu.petrescue.config.captcha.AliyunCaptchaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.VERIFICATION_CODE_VERIFICATION_EXCEPTION;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 阿里云验证码 2.0 工具类
 * - 核心：VerifyIntelligentCaptcha（服务端校验）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AliyunCaptchaUtil {
    private final AliyunCaptchaProperties aliyunCaptchaProperties;

    /**
     * 校验前端传过来的 captchaVerifyParam
     *
     * @param captchaVerifyParam 前端回调里的加密字符串
     * @return true=验证通过
     */
    public boolean verify(String captchaVerifyParam) {
        try {
            // 1) 初始化 Client 配置
            Config config = new Config()
                    .setAccessKeyId(aliyunCaptchaProperties.getAccessKeyId())
                    .setAccessKeySecret(aliyunCaptchaProperties.getAccessKeySecret())
                    .setEndpoint("captcha.cn-shanghai.aliyuncs.com");
            // 无需设置 Endpoint，SDK 会自动路由到正确的服务器

            Client client = new Client(config);

            // 2) 构造请求对象
            VerifyIntelligentCaptchaRequest request = new VerifyIntelligentCaptchaRequest()
                    .setSceneId(aliyunCaptchaProperties.getSceneId())
                    .setCaptchaVerifyParam(captchaVerifyParam);

            // 3) 发起校验
            VerifyIntelligentCaptchaResponse response = client.verifyIntelligentCaptcha(request);

            // 4) 判断结果：getBody().getResult() 直接返回 boolean
            return response.getBody().getResult().getVerifyResult();
            
        } catch (Exception e) {
            // 开发环境可以打印堆栈，生产环境建议只记录日志
            log.error("阿里云验证码校验异常: {}", e.getMessage());
            throw exception(VERIFICATION_CODE_VERIFICATION_EXCEPTION);
        }
    }
}
