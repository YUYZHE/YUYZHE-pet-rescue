package com.yu.petrescue.recommendation.algorithm;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 推荐评分结果
 * <p>
 * 表示一对用户-动物的可解释推荐评分结果，
 * 包含总分、推荐理由、匹配标签和各维度评分明细。
 * 用于向用户展示为什么推荐这个动物。
 * </p>
 */
@Data
public class RecommendationScore {

    /**
     * 算法版本号
     */
    private String version;

    /**
     * 总评分（0~1之间）
     */
    private BigDecimal total;

    /**
     * 推荐理由摘要（用于前端展示）
     */
    private String reason;

    /**
     * 匹配标签列表（如"物种偏好"、"同城便利"等高分维度标签）
     */
    private List<String> tags = new ArrayList<>();

    /**
     * 各维度评分明细列表
     */
    private List<RecommendationScoreItem> items = new ArrayList<>();
}
