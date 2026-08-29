package com.yu.petrescue.user.dto.req;

import lombok.Data;

@Data
public class AppLogoutReq {

    private String refreshToken;
}
