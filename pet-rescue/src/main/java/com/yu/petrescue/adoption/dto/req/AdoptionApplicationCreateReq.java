package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养申请（当前状态）创建请求
 */
@Data
public class AdoptionApplicationCreateReq {

    /**
     * 申请人ID（逻辑关联 pr_user.id）
     */
    @NotNull
    private Long userId;

    /**
     * 目标动物ID（逻辑关联 pr_animal.id）
     */
    @NotNull
    private Long animalId;

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @NotNull
    private Long organizationId;

    /**
     * 匹配分数(0~1)
     */
    @NotNull
    private BigDecimal matchScore;

    /**
     * 0=pending_review,1=scheduled,2=interview,3=trial,4=pending_confirm,5=approved,6=rejected,7=cancelled
     */
    @NotNull
    private Integer currentStatus;

    /**
     * 申请备注
     */
    private String applyNote;

    /**
     * 申请时间
     */
    @NotNull
    private LocalDateTime applyAt;

}
