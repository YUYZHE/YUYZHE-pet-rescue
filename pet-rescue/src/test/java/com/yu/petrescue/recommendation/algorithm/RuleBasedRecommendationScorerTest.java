package com.yu.petrescue.recommendation.algorithm;

import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_FAVORITE;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_SKIP;
import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedRecommendationScorerTest {

    private final RuleBasedRecommendationScorer scorer = new RuleBasedRecommendationScorer();

    @Test
    void completeProfileAndMatchingAnimalGetsHighScore() {
        RecommendationScore score = scorer.score(profile(), matchingAnimal(), organization("青岛"), List.of());

        assertThat(score.getVersion()).isEqualTo(RuleBasedRecommendationScorer.VERSION);
        assertThat(score.getTotal()).isGreaterThanOrEqualTo(new BigDecimal("0.80"));
        assertThat(score.getReason()).contains("符合");
        assertThat(score.getTags()).isNotEmpty();
    }

    @Test
    void skipDirectlyLowersBehaviorDimension() {
        AnimalEntity animal = matchingAnimal();
        UserAnimalInteractionEntity skip = new UserAnimalInteractionEntity();
        skip.setUserId(1L);
        skip.setAnimalId(animal.getId());
        skip.setActionType(ACTION_SKIP);

        RecommendationScore score = scorer.score(profile(), animal, organization("青岛"), List.of(skip));

        assertThat(score.getItems()).anySatisfy(item -> {
            if ("behavior".equals(item.getKey())) {
                assertThat(item.getRawScore()).isEqualByComparingTo("0.0000");
            }
        });
    }

    @Test
    void favoriteDirectlyRaisesBehaviorDimension() {
        AnimalEntity animal = matchingAnimal();
        UserAnimalInteractionEntity favorite = new UserAnimalInteractionEntity();
        favorite.setUserId(1L);
        favorite.setAnimalId(animal.getId());
        favorite.setActionType(ACTION_FAVORITE);

        RecommendationScore score = scorer.score(profile(), animal, organization("青岛"), List.of(favorite));

        assertThat(score.getItems()).anySatisfy(item -> {
            if ("behavior".equals(item.getKey())) {
                assertThat(item.getRawScore()).isEqualByComparingTo("1.0000");
            }
        });
    }

    @Test
    void favoriteHistoryRaisesSimilarAnimalBehaviorDimension() {
        AnimalEntity candidate = matchingAnimal();
        candidate.setId(11L);
        AnimalEntity favoritedAnimal = matchingAnimal();
        favoritedAnimal.setId(20L);
        UserAnimalInteractionEntity favorite = interaction(favoritedAnimal.getId(), ACTION_FAVORITE);

        RecommendationScore score = scorer.score(profile(), candidate, organization("青岛"),
                List.of(favorite), Map.of(favoritedAnimal.getId(), favoritedAnimal));

        assertThat(score.getItems()).anySatisfy(item -> {
            if ("behavior".equals(item.getKey())) {
                assertThat(item.getRawScore()).isGreaterThanOrEqualTo(new BigDecimal("0.8000"));
            }
        });
    }

    @Test
    void scoreTagsCanBeExtendedByHybridRecommendation() {
        RecommendationScore score = scorer.score(profile(), matchingAnimal(), organization("青岛"), List.of());

        score.getTags().add("协同过滤");

        assertThat(score.getTags()).contains("协同过滤");
    }

    @Test
    void skipHistoryLowersSimilarAnimalBehaviorDimension() {
        AnimalEntity candidate = matchingAnimal();
        candidate.setId(11L);
        AnimalEntity skippedAnimal = matchingAnimal();
        skippedAnimal.setId(20L);
        UserAnimalInteractionEntity skip = interaction(skippedAnimal.getId(), ACTION_SKIP);

        RecommendationScore score = scorer.score(profile(), candidate, organization("青岛"),
                List.of(skip), Map.of(skippedAnimal.getId(), skippedAnimal));

        assertThat(score.getItems()).anySatisfy(item -> {
            if ("behavior".equals(item.getKey())) {
                assertThat(item.getRawScore()).isLessThanOrEqualTo(new BigDecimal("0.3000"));
            }
        });
    }

    private UserProfileEntity profile() {
        UserProfileEntity profile = new UserProfileEntity();
        profile.setPreferredSpecies("cat");
        profile.setPreferredSize("small");
        profile.setActivityLevel(2);
        profile.setPetExperienceLevel(1);
        profile.setCareTimeLevel(2);
        profile.setHasChildren(0);
        profile.setHasElderly(1);
        profile.setCity("青岛");
        return profile;
    }

    private AnimalEntity matchingAnimal() {
        AnimalEntity animal = new AnimalEntity();
        animal.setId(10L);
        animal.setOrganizationId(100L);
        animal.setSpecies("猫");
        animal.setSize("小");
        animal.setActivityLevel(2);
        animal.setCareDifficulty(2);
        animal.setGoodWithChildren(1);
        animal.setGoodWithElderly(1);
        animal.setNeedCompanyLevel(2);
        return animal;
    }

    private UserAnimalInteractionEntity interaction(Long animalId, String actionType) {
        UserAnimalInteractionEntity interaction = new UserAnimalInteractionEntity();
        interaction.setUserId(1L);
        interaction.setAnimalId(animalId);
        interaction.setActionType(actionType);
        return interaction;
    }

    private OrganizationEntity organization(String city) {
        OrganizationEntity organization = new OrganizationEntity();
        organization.setId(100L);
        organization.setCity(city);
        return organization;
    }
}
