package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 试养记录更新请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdoptionTrialUpdateReq extends AdoptionTrialCreateReq {

    /**
     * 试养记录主键
     */
    @NotNull
    private Long id;
}
