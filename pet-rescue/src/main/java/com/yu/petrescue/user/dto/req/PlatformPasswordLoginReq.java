package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.validation.StringIn;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 平台端密码登录请求。
 */
@Data
public class PlatformPasswordLoginReq {

    @NotBlank(message = "账号类型不能为空")
    @StringIn(values = {"phone", "email"}, message = "账号类型必须是 phone 或 email")
    private String accountType;

    @NotBlank(message = "账号不能为空")
    private String account;

    private String countryCode;

    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 密码是否经过 RSA 公钥加密。
     */
    private boolean encrypted;

    private String deviceId;

    private String deviceName;

    private String clientType;
}
