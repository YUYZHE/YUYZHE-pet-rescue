package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Current user's adoption agreement signing request.
 */
@Data
public class AppAdoptionAgreementSignReq {

    @NotBlank(message = "签名不能为空")
    @Size(max = 255, message = "签名不能超过255字")
    private String signature;
}
