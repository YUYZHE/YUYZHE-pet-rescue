package com.yu.petrescue.recommendation.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendationExplanationResp;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendedAnimalResp;
import com.yu.petrescue.recommendation.service.RecommendationService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端推荐控制器
 * <p>
 * 提供用户端动物推荐列表分页查询接口。
 * 推荐结果基于用户画像、行为记录和规则引擎计算得出。
 * </p>
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/recommendations")
public class AppRecommendationController {

    private final RecommendationService recommendationService;

    /**
     * 分页查询推荐动物列表
     * <p>
     * 返回当前登录用户的推荐动物列表，支持分页和强制刷新。
     * 推荐结果会根据缓存过期时间和用户最新行为自动重新计算。
     * </p>
     *
     * @param req 推荐分页请求，包含页码、页大小和刷新标志
     * @return 推荐动物分页列表响应
     */
    @GetMapping("/animals/page")
    public ApiResponse<IPage<AppRecommendedAnimalResp>> pageRecommendedAnimals(@Valid AppRecommendationPageReq req) {
        return ApiResponse.success(recommendationService.pageRecommendedAnimals(req));
    }

    /**
     * 查询动物详情页推荐解释。
     *
     * @param animalId 动物ID
     * @param req      推荐上下文，包含用户本次选择的位置
     * @return 推荐解释
     */
    @GetMapping("/animals/{animalId}/explanation")
    public ApiResponse<AppRecommendationExplanationResp> getAnimalExplanation(@PathVariable @NotNull @Positive Long animalId,
                                                                              @Valid AppRecommendationPageReq req) {
        return ApiResponse.success(recommendationService.getAnimalExplanation(animalId, req));
    }
}
