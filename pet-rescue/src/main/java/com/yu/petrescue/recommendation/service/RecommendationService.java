package com.yu.petrescue.recommendation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendationExplanationResp;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendedAnimalResp;

/**
 * 推荐服务接口。
 */
public interface RecommendationService {

    IPage<AppRecommendedAnimalResp> pageRecommendedAnimals(AppRecommendationPageReq req);

    AppRecommendationExplanationResp getAnimalExplanation(Long animalId, AppRecommendationPageReq req);

    void recompute(Long userId, AppRecommendationPageReq req, String algorithmVersion);
}
