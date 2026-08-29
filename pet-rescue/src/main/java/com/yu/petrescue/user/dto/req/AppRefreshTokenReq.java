package com.yu.petrescue.user.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AppRefreshTokenReq {

    @NotBlank(message = "刷新令牌不能为空")
    private String refreshToken;

    private String deviceId;

    private String clientType;
}
