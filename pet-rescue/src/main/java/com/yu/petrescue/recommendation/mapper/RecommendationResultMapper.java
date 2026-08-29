package com.yu.petrescue.recommendation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.recommendation.entity.RecommendationResultEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 推荐结果缓存 Mapper 接口
 */
@Mapper
public interface RecommendationResultMapper extends BaseMapper<RecommendationResultEntity> {

    @Insert("""
            INSERT INTO pr_recommendation_result
                (user_id, animal_id, score, algorithm_version, computed_at, reason, score_detail)
            VALUES
                (#{userId}, #{animalId}, #{score}, #{algorithmVersion}, #{computedAt}, #{reason}, #{scoreDetail})
            ON DUPLICATE KEY UPDATE
                score = VALUES(score),
                computed_at = VALUES(computed_at),
                reason = VALUES(reason),
                score_detail = VALUES(score_detail)
            """)
    int upsert(RecommendationResultEntity entity);
}
