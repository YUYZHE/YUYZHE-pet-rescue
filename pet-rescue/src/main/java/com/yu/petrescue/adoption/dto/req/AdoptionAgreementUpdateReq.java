package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养协议更新请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdoptionAgreementUpdateReq extends AdoptionAgreementCreateReq {

    /**
     * 协议主键
     */
    @NotNull
    private Long id;
}
