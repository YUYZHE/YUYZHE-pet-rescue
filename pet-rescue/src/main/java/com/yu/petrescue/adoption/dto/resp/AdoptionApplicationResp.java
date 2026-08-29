package com.yu.petrescue.adoption.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养申请（当前状态）响应对象
 */
@Data
public class AdoptionApplicationResp {

    /**
     * 领养申请主键
     */
    private Long id;

    /**
     * 申请人ID（逻辑关联 pr_user.id）
     */
    private Long userId;

    /**
     * 目标动物ID（逻辑关联 pr_animal.id）
     */
    private Long animalId;

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    private Long organizationId;

    /**
     * 匹配分数(0~1)
     */
    private BigDecimal matchScore;

    /**
     * 0=pending_review,1=scheduled,2=interview,3=trial,4=pending_confirm,5=approved,6=rejected,7=cancelled
     */
    private Integer currentStatus;

    /**
     * 申请备注
     */
    private String applyNote;

    /**
     * 申请时间
     */
    private LocalDateTime applyAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}
