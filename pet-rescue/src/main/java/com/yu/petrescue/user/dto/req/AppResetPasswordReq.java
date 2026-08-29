package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.validation.StringIn;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AppResetPasswordReq {

    @NotBlank(message = "账号类型不能为空")
    @StringIn(values = {"phone", "email"}, message = "账号类型必须是 phone 或 email")
    private String accountType;

    @NotBlank(message = "账号不能为空")
    private String account;

    private String countryCode;

    @NotBlank(message = "验证码不能为空")
    private String code;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 72, message = "新密码长度需为 6-72 位")
    private String newPassword;

    private String captchaVerifyParam;

    /**
     * 密码是否经过 RSA 公钥加密。
     */
    private boolean encrypted;
}
