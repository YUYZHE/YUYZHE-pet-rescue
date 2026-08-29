package com.yu.petrescue.recommendation.service.impl;

import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import com.yu.petrescue.recommendation.service.RecommendationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 推荐重算异步包装组件。
 * <p>
 * Spring {@code @Async} 要求放在独立 Bean 中——同类 self-invocation 会绕过代理
 * 退化为同步执行。本组件委托 {@link RecommendationService#recompute}，
 * 使缓存过期时触发后台刷新而不阻塞当前请求。
 */
@Component
@Slf4j
public class RecommendationRefreshTask {

    private final RecommendationService recommendationService;

    public RecommendationRefreshTask(@Lazy RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @Async("recommendationExecutor")
    public void triggerAsyncRecompute(Long userId, AppRecommendationPageReq req, String algorithmVersion) {
        try {
            log.debug("推荐异步重算开始, userId={}, version={}", userId, algorithmVersion);
            recommendationService.recompute(userId, req, algorithmVersion);
            log.debug("推荐异步重算完成, userId={}, version={}", userId, algorithmVersion);
        } catch (RuntimeException ex) {
            log.warn("推荐异步重算失败, userId={}, version={}", userId, algorithmVersion, ex);
        }
    }
}
