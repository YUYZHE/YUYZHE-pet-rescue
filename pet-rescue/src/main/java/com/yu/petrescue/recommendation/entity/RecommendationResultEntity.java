package com.yu.petrescue.recommendation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 推荐结果缓存实体
 * <p>
 * 存储用户对动物的推荐评分缓存结果，避免每次查询都重新计算。
 * 包含用户ID、动物ID、推荐算法版本号、评分、计算时间、
 * 推荐理由摘要和分项得分明细。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_recommendation_result")
public class RecommendationResultEntity extends BaseIdEntity {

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
     * 推荐分数（0~1之间）
     */
    @TableField("score")
    private BigDecimal score;

    /**
     * 推荐算法版本号（如rule-v1）
     */
    @TableField("algorithm_version")
    private String algorithmVersion;

    /**
     * 推荐计算时间
     */
    @TableField("computed_at")
    private LocalDateTime computedAt;

    /**
     * 推荐理由摘要（用于前端展示）
     */
    @TableField("reason")
    private String reason;

    /**
     * 分项得分明细（JSON格式）
     */
    @TableField("score_detail")
    private String scoreDetail;

}
