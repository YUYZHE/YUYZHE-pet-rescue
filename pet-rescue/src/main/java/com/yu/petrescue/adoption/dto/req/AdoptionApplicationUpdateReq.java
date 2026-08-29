package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养申请（当前状态）更新请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdoptionApplicationUpdateReq extends AdoptionApplicationCreateReq {

    /**
     * 领养申请主键
     */
    @NotNull
    private Long id;
}
