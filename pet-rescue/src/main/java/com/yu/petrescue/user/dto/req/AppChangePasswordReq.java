package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.validation.StringIn;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AppChangePasswordReq {

    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 72, message = "新密码长度需为 6-72 位")
    private String newPassword;

    /**
     * 密码是否经过 RSA 公钥加密。
     */
    private boolean encrypted;

    @StringIn(values = {"phone", "email"}, message = "验证账号类型必须是 phone 或 email")
    private String verificationAccountType;

    private String verificationAccount;

    private String countryCode;

    private String code;

    private String captchaVerifyParam;
}
