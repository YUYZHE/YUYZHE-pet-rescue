package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养回访打卡更新请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdoptionCheckinUpdateReq extends AdoptionCheckinCreateReq {

    /**
     * 回访主键
     */
    @NotNull
    private Long id;
}
