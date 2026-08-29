package com.yu.petrescue.recommendation.algorithm;

import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_APPLY;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_FAVORITE;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_SHARE;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_SKIP;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_VIEW;

/**
 * 用户协同过滤评分器。
 * <p>
 * 基于用户-动物交互矩阵计算用户相似度，再用相似用户的行为为候选动物补充分数。
 * </p>
 */
@Component
public class CollaborativeFilteringScorer {

    private static final BigDecimal NEUTRAL_SCORE = bd("0.5000");
    private static final double MIN_SIMILARITY = 0.0001D;
    private static final double NORMALIZE_BASE = 10.0D;

    public Map<Long, CollaborativeScore> score(Long currentUserId,
                                               Collection<UserAnimalInteractionEntity> interactions,
                                               Collection<Long> candidateAnimalIds) {
        Map<Long, CollaborativeScore> neutralScores = neutralScores(candidateAnimalIds);
        if (currentUserId == null || CollectionUtils.isEmpty(interactions) || CollectionUtils.isEmpty(candidateAnimalIds)) {
            return neutralScores;
        }

        Map<Long, Map<Long, Double>> userVectors = buildUserVectors(interactions);
        Map<Long, Double> currentVector = userVectors.get(currentUserId);
        if (CollectionUtils.isEmpty(currentVector)) {
            return neutralScores;
        }

        Set<Long> candidates = candidateAnimalIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Double> candidateTotals = new LinkedHashMap<>();
        Map<Long, Integer> candidateNeighborCounts = new LinkedHashMap<>();

        userVectors.forEach((userId, vector) -> {
            if (Objects.equals(userId, currentUserId)) {
                return;
            }
            double similarity = cosineSimilarity(currentVector, vector);
            if (similarity <= MIN_SIMILARITY) {
                return;
            }
            for (Long candidateId : candidates) {
                if (currentVector.containsKey(candidateId)) {
                    continue;
                }
                double rating = vector.getOrDefault(candidateId, 0.0D);
                if (rating == 0.0D) {
                    continue;
                }
                candidateTotals.merge(candidateId, similarity * rating, Double::sum);
                candidateNeighborCounts.merge(candidateId, 1, Integer::sum);
            }
        });

        if (candidateTotals.isEmpty()) {
            return neutralScores;
        }

        Map<Long, CollaborativeScore> scores = new LinkedHashMap<>();
        for (Long candidateId : neutralScores.keySet()) {
            Double total = candidateTotals.get(candidateId);
            Integer neighborCount = candidateNeighborCounts.get(candidateId);
            if (total == null || neighborCount == null || neighborCount <= 0) {
                scores.put(candidateId, neutral());
                continue;
            }
            scores.put(candidateId, toCollaborativeScore(total, neighborCount));
        }
        return scores;
    }

    private Map<Long, Map<Long, Double>> buildUserVectors(Collection<UserAnimalInteractionEntity> interactions) {
        Map<Long, Map<Long, Double>> vectors = new LinkedHashMap<>();
        for (UserAnimalInteractionEntity interaction : interactions) {
            if (interaction.getUserId() == null
                    || interaction.getAnimalId() == null
                    || !StringUtils.hasText(interaction.getActionType())) {
                continue;
            }
            double rating = actionRating(interaction.getActionType());
            if (rating == 0.0D) {
                continue;
            }
            vectors.computeIfAbsent(interaction.getUserId(), ignored -> new LinkedHashMap<>())
                    .merge(interaction.getAnimalId(), rating, Double::sum);
        }
        return vectors;
    }

    private double cosineSimilarity(Map<Long, Double> left, Map<Long, Double> right) {
        if (CollectionUtils.isEmpty(left) || CollectionUtils.isEmpty(right)) {
            return 0.0D;
        }
        double dot = 0.0D;
        for (Map.Entry<Long, Double> entry : left.entrySet()) {
            dot += entry.getValue() * right.getOrDefault(entry.getKey(), 0.0D);
        }
        if (dot <= 0.0D) {
            return 0.0D;
        }
        double leftNorm = norm(left.values());
        double rightNorm = norm(right.values());
        if (leftNorm == 0.0D || rightNorm == 0.0D) {
            return 0.0D;
        }
        return dot / (leftNorm * rightNorm);
    }

    private double norm(Collection<Double> values) {
        return Math.sqrt(values.stream().mapToDouble(value -> value * value).sum());
    }

    private double actionRating(String actionType) {
        return switch (actionType) {
            case ACTION_APPLY -> 5.0D;
            case ACTION_FAVORITE -> 4.0D;
            case ACTION_SHARE -> 2.0D;
            case ACTION_VIEW -> 1.0D;
            case ACTION_SKIP -> -3.0D;
            default -> 0.0D;
        };
    }

    private CollaborativeScore toCollaborativeScore(double total, int neighborCount) {
        double offset = Math.max(-0.45D, Math.min(0.45D, total / NORMALIZE_BASE));
        BigDecimal score = BigDecimal.valueOf(0.5D + offset).setScale(4, RoundingMode.HALF_UP);
        String reason = total >= 0
                ? "与你兴趣相近的用户也关注了这类宠物"
                : "与你兴趣相近的用户较少选择这类宠物";
        return new CollaborativeScore(score, true, reason, neighborCount);
    }

    private Map<Long, CollaborativeScore> neutralScores(Collection<Long> candidateAnimalIds) {
        if (CollectionUtils.isEmpty(candidateAnimalIds)) {
            return Collections.emptyMap();
        }
        return candidateAnimalIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toMap(
                        animalId -> animalId,
                        animalId -> neutral(),
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
    }

    private CollaborativeScore neutral() {
        return new CollaborativeScore(NEUTRAL_SCORE, false, "暂无足够协同过滤行为数据，使用规则推荐结果", 0);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    public record CollaborativeScore(BigDecimal score, boolean hasSignal, String reason, int neighborCount) {
    }
}
