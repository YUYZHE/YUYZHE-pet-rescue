package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 试养记录响应对象
 */
@Data
public class AdoptionTrialResp {

    /**
     * 试养记录主键
     */
    private Long id;

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    private Long applicationId;

    /**
     * 试养开始时间
     */
    private LocalDateTime startAt;

    /**
     * 试养结束时间
     */
    private LocalDateTime endAt;

    /**
     * 0=ongoing,1=completed,2=terminated
     */
    private Integer status;

    /**
     * 管理员评价
     */
    private String evaluation;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}
