package com.yu.petrescue.recommendation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.recommendation.entity.RecommendationResultEntity;
import com.yu.petrescue.recommendation.mapper.RecommendationResultMapper;
import com.yu.petrescue.recommendation.service.RecommendationResultService;
import org.springframework.stereotype.Service;

/**
 * RecommendationResult 服务实现。
 */
@Service
public class RecommendationResultServiceImpl extends ServiceImpl<RecommendationResultMapper, RecommendationResultEntity> implements RecommendationResultService {
}