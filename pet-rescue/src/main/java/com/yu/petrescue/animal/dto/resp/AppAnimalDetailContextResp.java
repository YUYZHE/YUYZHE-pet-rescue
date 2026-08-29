package com.yu.petrescue.animal.dto.resp;

import com.yu.petrescue.adoption.dto.resp.AppAdoptionActiveResp;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendationExplanationResp;
import lombok.Data;

/**
 * App端宠物详情页聚合上下文。
 * <p>
 * 将动物详情、收藏状态、活跃领养申请、推荐解释合并为一个响应，
 * 使移动端详情页一次请求即可完成首屏渲染，替代原来的四次串行请求。
 */
@Data
public class AppAnimalDetailContextResp {

    private AppAnimalDetailResp animal;

    private Boolean favorited;

    private AppAdoptionActiveResp activeApplication;

    private AppRecommendationExplanationResp recommendationExplanation;
}
