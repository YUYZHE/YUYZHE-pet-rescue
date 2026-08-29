package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养状态流转历史更新请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdoptionHistoryUpdateReq extends AdoptionHistoryCreateReq {

    /**
     * 历史记录主键
     */
    @NotNull
    private Long id;
}
