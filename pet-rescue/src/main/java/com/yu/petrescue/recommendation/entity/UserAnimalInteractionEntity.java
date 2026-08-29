package com.yu.petrescue.recommendation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户动物交互记录实体
 * <p>
 * 记录用户对动物的各种交互行为（浏览、收藏、跳过、申请、分享等），
 * 这些行为数据会被推荐算法用于计算个性化推荐结果。
 * 同一用户对同一动物的同一行为具有唯一性约束。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_user_animal_interaction")
public class UserAnimalInteractionEntity extends BaseIdEntity {

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 动物ID（逻辑关联 pr_animal.id）
     */
    @TableField("animal_id")
    private Long animalId;

    /**
     * 行为类型（view/favorite/apply/skip/share等）
     */
    @TableField("action_type")
    private String actionType;

    /**
     * 行为权重（不同行为类型的权重值）
     */
    @TableField("weight")
    private BigDecimal weight;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}
