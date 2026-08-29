package com.yu.petrescue.adoption.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养申请（当前状态）实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_adoption_application")
public class AdoptionApplicationEntity extends BaseIdEntity {

    /**
     * 申请人ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 目标动物ID（逻辑关联 pr_animal.id）
     */
    @TableField("animal_id")
    private Long animalId;

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 匹配分数(0~1)
     */
    @TableField("match_score")
    private BigDecimal matchScore;

    /**
     * 0=pending_review,1=scheduled,2=interview,3=trial,4=pending_confirm,5=approved,6=rejected,7=cancelled
     */
    @TableField("current_status")
    private Integer currentStatus;

    /**
     * 申请备注
     */
    @TableField("apply_note")
    private String applyNote;

    /**
     * 申请时间
     */
    @TableField("apply_at")
    private LocalDateTime applyAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
