package com.yu.petrescue.recommendation.algorithm;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 推荐评分维度明细
 * <p>
 * 表示推荐算法中某一维度的评分信息，
 * 包含维度名称、权重、原始评分、加权评分和评分原因。
 * 用于向用户解释推荐结果的计算过程。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationScoreItem {

    /**
     * 维度标识（如species、size、activity等）
     */
    private String key;

    /**
     * 维度名称（如"物种偏好"、"体型偏好"等）
     */
    private String name;

    /**
     * 维度权重（该维度在总分中的占比）
     */
    private BigDecimal weight;

    /**
     * 原始评分（0~1之间，归一化后的值）
     */
    private BigDecimal rawScore;

    /**
     * 加权评分（原始评分 * 权重）
     */
    private BigDecimal weightedScore;

    /**
     * 评分原因（用于前端展示该维度的匹配情况）
     */
    private String reason;
}
