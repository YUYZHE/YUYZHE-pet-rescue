package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.validation.StringIn;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AppBindAccountReq {

    @NotBlank(message = "账号类型不能为空")
    @StringIn(values = {"phone", "email"}, message = "账号类型必须是 phone 或 email")
    private String accountType;

    @NotBlank(message = "账号不能为空")
    private String account;

    private String countryCode;

    @NotBlank(message = "验证码不能为空")
    private String code;
}
