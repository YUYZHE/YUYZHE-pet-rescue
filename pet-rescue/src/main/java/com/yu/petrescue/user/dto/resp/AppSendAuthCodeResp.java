package com.yu.petrescue.user.dto.resp;

import lombok.Data;

@Data
public class AppSendAuthCodeResp {

    private Long expiresIn;

    private Long resendAfter;

    private String debugCode;
}
