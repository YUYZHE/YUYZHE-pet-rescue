package com.yu.petrescue.recommendation.algorithm;

import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_APPLY;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_FAVORITE;
import static org.assertj.core.api.Assertions.assertThat;

class CollaborativeFilteringScorerTest {

    private final CollaborativeFilteringScorer scorer = new CollaborativeFilteringScorer();

    @Test
    void similarUserBehaviorRaisesUnseenCandidateScore() {
        List<UserAnimalInteractionEntity> interactions = List.of(
                interaction(1L, 10L, ACTION_FAVORITE),
                interaction(2L, 10L, ACTION_FAVORITE),
                interaction(2L, 20L, ACTION_APPLY),
                interaction(3L, 30L, ACTION_FAVORITE)
        );

        Map<Long, CollaborativeFilteringScorer.CollaborativeScore> scores =
                scorer.score(1L, interactions, List.of(20L, 30L));

        assertThat(scores.get(20L).hasSignal()).isTrue();
        assertThat(scores.get(20L).score()).isGreaterThan(new BigDecimal("0.5000"));
        assertThat(scores.get(20L).reason()).contains("兴趣相近");
        assertThat(scores.get(20L).score()).isGreaterThan(scores.get(30L).score());
    }

    @Test
    void noCurrentUserBehaviorReturnsNeutralScore() {
        List<UserAnimalInteractionEntity> interactions = List.of(
                interaction(2L, 10L, ACTION_FAVORITE),
                interaction(2L, 20L, ACTION_APPLY)
        );

        Map<Long, CollaborativeFilteringScorer.CollaborativeScore> scores =
                scorer.score(1L, interactions, List.of(20L));

        assertThat(scores.get(20L).hasSignal()).isFalse();
        assertThat(scores.get(20L).score()).isEqualByComparingTo("0.5000");
        assertThat(scores.get(20L).reason()).contains("暂无足够");
    }

    private UserAnimalInteractionEntity interaction(Long userId, Long animalId, String actionType) {
        UserAnimalInteractionEntity interaction = new UserAnimalInteractionEntity();
        interaction.setUserId(userId);
        interaction.setAnimalId(animalId);
        interaction.setActionType(actionType);
        return interaction;
    }
}
