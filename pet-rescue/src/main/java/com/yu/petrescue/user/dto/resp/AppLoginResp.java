package com.yu.petrescue.user.dto.resp;

import java.util.List;
import lombok.Data;

@Data
public class AppLoginResp {

    private String accessToken;

    private String refreshToken;

    private String tokenName;

    private String tokenPrefix;

    private Long expiresIn;

    private Long refreshExpiresIn;

    private AppAuthUserResp user;

    private List<String> roles;

    private List<String> permissions;
}
