package com.yu.petrescue.user.dto.resp;

import lombok.Data;

@Data
public class AppAuthTokenResp {

    private String accessToken;

    private String refreshToken;

    private String tokenName;

    private String tokenPrefix;

    private Long expiresIn;

    private Long refreshExpiresIn;
}
