package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 试养记录创建请求
 */
@Data
public class AdoptionTrialCreateReq {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @NotNull
    private Long applicationId;

    /**
     * 试养开始时间
     */
    @NotNull
    private LocalDateTime startAt;

    /**
     * 试养结束时间
     */
    @NotNull
    private LocalDateTime endAt;

    /**
     * 0=ongoing,1=completed,2=terminated
     */
    @NotNull
    private Integer status;

    /**
     * 管理员评价
     */
    private String evaluation;

}
