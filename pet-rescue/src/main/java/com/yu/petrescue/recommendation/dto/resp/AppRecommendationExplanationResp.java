package com.yu.petrescue.recommendation.dto.resp;

import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

/**
 * App端动物详情推荐解释响应。
 */
@Data
public class AppRecommendationExplanationResp {

    private Long animalId;

    private BigDecimal score;

    private Integer matchPercent;

    private String reason;

    private List<String> tags;

    private List<Dimension> dimensions;

    @Data
    public static class Dimension {

        private String key;

        private String name;

        private Integer matchPercent;

        private String reason;
    }
}
