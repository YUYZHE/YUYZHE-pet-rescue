package com.yu.petrescue.recommendation.algorithm;

import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.common.util.GeoDistanceUtil;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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
 * 基于规则的推荐评分器
 * <p>
 * MVP阶段推荐算法实现，采用内容匹配+可解释评分策略。
 * 通过8个维度对用户画像与动物特征进行匹配评分，
 * 每个维度都有独立的权重、评分规则和解释原因。
 * </p>
 * <p>
 * <b>评分维度：</b>
 * <ul>
 *   <li>物种偏好（20%）- 用户偏好的动物物种与实际动物是否匹配</li>
 *   <li>体型偏好（12%）- 用户偏好的体型与实际动物是否匹配</li>
 *   <li>活跃度匹配（15%）- 用户活跃度与动物活跃度是否匹配</li>
 *   <li>照护难度（15%）- 用户养宠经验+照护时间与动物照护难度的匹配度</li>
 *   <li>家庭成员适配（12%）- 动物是否适合用户的家庭环境（儿童/老人）</li>
 *   <li>陪伴时间匹配（10%）- 用户可提供的陪伴时间与动物需求是否匹配</li>
 *   <li>地域便利（8%）- 用户所在城市与救助机构是否同城</li>
 *   <li>行为反馈（8%）- 用户历史交互行为（收藏/跳过等）</li>
 * </ul>
 * </p>
 */
@Component
public class RuleBasedRecommendationScorer {

    /**
     * 当前算法版本号
     */
    public static final String VERSION = "rule-v1";

    /**
     * 物种偏好维度权重
     */
    private static final BigDecimal SPECIES_WEIGHT = bd("0.20");
    /**
     * 体型偏好维度权重
     */
    private static final BigDecimal SIZE_WEIGHT = bd("0.12");
    /**
     * 活跃度匹配维度权重
     */
    private static final BigDecimal ACTIVITY_WEIGHT = bd("0.15");
    /**
     * 照护难度维度权重
     */
    private static final BigDecimal CARE_DIFFICULTY_WEIGHT = bd("0.15");
    /**
     * 家庭成员适配维度权重
     */
    private static final BigDecimal FAMILY_WEIGHT = bd("0.12");
    /**
     * 陪伴时间匹配维度权重
     */
    private static final BigDecimal COMPANY_WEIGHT = bd("0.10");
    /**
     * 地域便利维度权重
     */
    private static final BigDecimal CITY_WEIGHT = bd("0.08");
    /**
     * 行为反馈维度权重
     */
    private static final BigDecimal BEHAVIOR_WEIGHT = bd("0.08");

    /**
     * 计算用户与动物的推荐评分
     * <p>
     * 根据用户画像、动物信息、救助机构信息和历史交互行为，
     * 计算8个维度的评分并汇总为总分。
     * </p>
     *
     * @param profile      用户画像（可能为null，表示新用户）
     * @param animal       动物信息
     * @param organization 救助机构信息
     * @param interactions 用户历史交互行为列表
     * @return 推荐评分结果（包含总分、各维度明细、推荐理由和标签）
     */
    public RecommendationScore score(UserProfileEntity profile,
                                     AnimalEntity animal,
                                     OrganizationEntity organization,
                                     Collection<UserAnimalInteractionEntity> interactions) {
        return score(profile, animal, organization, interactions, Map.of());
    }

    /**
     * 计算用户与动物的推荐评分，并结合历史互动动物特征进行轻量重排。
     *
     * @param interactedAnimalMap 历史互动过的动物信息，用于从行为中提取物种、体型、活跃度等偏好
     */
    public RecommendationScore score(UserProfileEntity profile,
                                     AnimalEntity animal,
                                     OrganizationEntity organization,
                                     Collection<UserAnimalInteractionEntity> interactions,
                                     Map<Long, AnimalEntity> interactedAnimalMap) {
        return score(profile, animal, organization, interactions, interactedAnimalMap, null, null, null);
    }

    /**
     * 计算用户与动物的推荐评分，并使用本次查询位置覆盖用户画像城市。
     * <p>
     * requestCity/requestLatitude/requestLongitude 只代表用户本次浏览位置，不写入用户画像。
     * </p>
     */
    public RecommendationScore score(UserProfileEntity profile,
                                     AnimalEntity animal,
                                     OrganizationEntity organization,
                                     Collection<UserAnimalInteractionEntity> interactions,
                                     Map<Long, AnimalEntity> interactedAnimalMap,
                                     String requestCity,
                                     BigDecimal requestLatitude,
                                     BigDecimal requestLongitude) {
        List<RecommendationScoreItem> items = new ArrayList<>();
        // 步骤1：计算各维度评分
        items.add(item("species", "物种偏好", SPECIES_WEIGHT, speciesScore(profile, animal), speciesReason(profile, animal)));
        items.add(item("size", "体型偏好", SIZE_WEIGHT, sizeScore(profile, animal), sizeReason(profile, animal)));
        items.add(item("activity", "活跃度匹配", ACTIVITY_WEIGHT, levelDistanceScore(
                profile == null ? null : profile.getActivityLevel(), animal.getActivityLevel()), "活跃度与日常运动习惯匹配"));
        items.add(item("careDifficulty", "照护难度", CARE_DIFFICULTY_WEIGHT, careDifficultyScore(profile, animal), "照护难度与养宠经验、照护时间匹配"));
        items.add(item("family", "家庭成员适配", FAMILY_WEIGHT, familyScore(profile, animal), "结合儿童、老人家庭情况判断适配度"));
        items.add(item("company", "陪伴时间匹配", COMPANY_WEIGHT, companyScore(profile, animal), "陪伴需求与每日照护时间匹配"));
        items.add(item("city", "地域便利", CITY_WEIGHT,
                cityScore(profile, organization, requestCity, requestLatitude, requestLongitude),
                cityReason(profile, organization, requestCity, requestLatitude, requestLongitude)));
        items.add(item("behavior", "行为反馈", BEHAVIOR_WEIGHT,
                behaviorScore(animal, interactions, interactedAnimalMap),
                behaviorReason(animal, interactions, interactedAnimalMap)));

        // 步骤2：计算加权总分，限制在[0,1]范围内
        BigDecimal total = items.stream()
                .map(RecommendationScoreItem::getWeightedScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .min(BigDecimal.ONE)
                .max(BigDecimal.ZERO)
                .setScale(4, RoundingMode.HALF_UP);

        // 步骤3：构建评分结果
        RecommendationScore score = new RecommendationScore();
        score.setVersion(VERSION);
        score.setTotal(total);
        score.setItems(items);
        score.setTags(buildTags(items));
        score.setReason(buildReason(items));
        return score;
    }

    /**
     * 创建评分维度项
     * <p>
     * 将原始评分归一化到[0,1]范围，并计算加权评分。
     * </p>
     */
    private RecommendationScoreItem item(String key, String name, BigDecimal weight, BigDecimal rawScore, String reason) {
        BigDecimal normalizedRaw = rawScore.max(BigDecimal.ZERO).min(BigDecimal.ONE).setScale(4, RoundingMode.HALF_UP);
        return new RecommendationScoreItem(
                key,
                name,
                weight,
                normalizedRaw,
                weight.multiply(normalizedRaw).setScale(4, RoundingMode.HALF_UP),
                reason
        );
    }

    /**
     * 计算物种偏好评分
     * <p>
     * 如果用户未限定物种偏好，给予中性分0.70；
     * 如果物种匹配，给予满分1.0；否则给予低分0.20。
     * </p>
     */
    private BigDecimal speciesScore(UserProfileEntity profile, AnimalEntity animal) {
        String preferred = normalizeSpecies(profile == null ? null : profile.getPreferredSpecies());
        String species = normalizeSpecies(animal.getSpecies());
        if (!StringUtils.hasText(preferred) || "any".equals(preferred)) {
            return bd("0.70");
        }
        return preferred.equals(species) ? BigDecimal.ONE : bd("0.20");
    }

    /**
     * 生成物种偏好评分原因
     */
    private String speciesReason(UserProfileEntity profile, AnimalEntity animal) {
        String preferred = normalizeSpecies(profile == null ? null : profile.getPreferredSpecies());
        if (!StringUtils.hasText(preferred) || "any".equals(preferred)) {
            return "未限定物种偏好，保留通用推荐分";
        }
        return preferred.equals(normalizeSpecies(animal.getSpecies())) ? "符合你的物种偏好" : "与物种偏好不完全一致";
    }

    /**
     * 计算体型偏好评分
     * <p>
     * 如果用户未限定体型偏好，给予中性分0.70；
     * 如果体型匹配，给予满分1.0；否则给予低分0.30。
     * </p>
     */
    private BigDecimal sizeScore(UserProfileEntity profile, AnimalEntity animal) {
        String preferred = normalizeSize(profile == null ? null : profile.getPreferredSize());
        String size = normalizeSize(animal.getSize());
        if (!StringUtils.hasText(preferred) || "any".equals(preferred)) {
            return bd("0.70");
        }
        return preferred.equals(size) ? BigDecimal.ONE : bd("0.30");
    }

    /**
     * 生成体型偏好评分原因
     */
    private String sizeReason(UserProfileEntity profile, AnimalEntity animal) {
        String preferred = normalizeSize(profile == null ? null : profile.getPreferredSize());
        if (!StringUtils.hasText(preferred) || "any".equals(preferred)) {
            return "未限定体型偏好，保留通用推荐分";
        }
        return preferred.equals(normalizeSize(animal.getSize())) ? "符合你的体型偏好" : "与体型偏好不完全一致";
    }

    /**
     * 计算等级距离评分
     * <p>
     * 根据用户等级与动物等级的差值计算评分：
     * 差值为0给满分1.0，差值为1给0.60，差值≥2给0.20。
     * 如果任一等级为空，给予中性分0.50。
     * </p>
     */
    private BigDecimal levelDistanceScore(Integer userLevel, Integer animalLevel) {
        if (userLevel == null || animalLevel == null) {
            return bd("0.50");
        }
        int diff = Math.abs(userLevel - animalLevel);
        return switch (diff) {
            case 0 -> BigDecimal.ONE;
            case 1 -> bd("0.60");
            default -> bd("0.20");
        };
    }

    /**
     * 计算照护难度评分
     * <p>
     * 根据用户养宠经验等级+照护时间等级综合计算用户能力等级，
     * 与动物照护难度进行比较：
     * 能力≥难度给满分1.0，能力+1=难度给0.50，差距更大给0.10。
     * </p>
     */
    private BigDecimal careDifficultyScore(UserProfileEntity profile, AnimalEntity animal) {
        Integer difficulty = animal.getCareDifficulty();
        if (difficulty == null || profile == null) {
            return bd("0.50");
        }
        int experience = profile.getPetExperienceLevel() == null ? 0 : profile.getPetExperienceLevel();
        int careTime = profile.getCareTimeLevel() == null ? 1 : profile.getCareTimeLevel();
        int ability = experience + careTime;
        // 计算用户能力等级（1-3级）
        int abilityLevel = ability >= 5 ? 3 : ability >= 3 ? 2 : 1;
        if (abilityLevel >= difficulty) {
            return BigDecimal.ONE;
        }
        if (abilityLevel + 1 == difficulty) {
            return bd("0.50");
        }
        return bd("0.10");
    }

    /**
     * 计算家庭成员适配评分
     * <p>
     * 根据用户家庭是否有儿童/老人，判断动物是否适合：
     * 如果有儿童/老人且动物友好，给满分1.0；否则给低分0.20。
     * 如果没有儿童/老人，给予中性分0.70。
     * 如果两者都有，取平均分。
     * </p>
     */
    private BigDecimal familyScore(UserProfileEntity profile, AnimalEntity animal) {
        if (profile == null) {
            return bd("0.50");
        }
        List<BigDecimal> scores = new ArrayList<>();
        if (Objects.equals(profile.getHasChildren(), 1)) {
            scores.add(Objects.equals(animal.getGoodWithChildren(), 1) ? BigDecimal.ONE : bd("0.20"));
        }
        if (Objects.equals(profile.getHasElderly(), 1)) {
            scores.add(Objects.equals(animal.getGoodWithElderly(), 1) ? BigDecimal.ONE : bd("0.20"));
        }
        if (scores.isEmpty()) {
            return bd("0.70");
        }
        return scores.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(scores.size()), 4, RoundingMode.HALF_UP);
    }

    /**
     * 计算陪伴时间匹配评分
     * <p>
     * 比较用户可提供的照护时间等级与动物需要陪伴的等级：
     * 用户时间≥动物需求给满分1.0，差1级给0.50，差≥2级给0.20。
     * </p>
     */
    private BigDecimal companyScore(UserProfileEntity profile, AnimalEntity animal) {
        Integer careTime = profile == null ? null : profile.getCareTimeLevel();
        Integer needCompany = animal.getNeedCompanyLevel();
        if (careTime == null || needCompany == null) {
            return bd("0.50");
        }
        int diff = careTime - needCompany;
        if (diff >= 0) {
            return BigDecimal.ONE;
        }
        if (diff == -1) {
            return bd("0.50");
        }
        return bd("0.20");
    }

    /**
     * 计算地域便利评分
     * <p>
     * 比较用户所在城市与救助机构所在城市：
     * 同城给满分1.0，不同城给0.20，信息不全给0.50。
     * </p>
     */
    private BigDecimal cityScore(UserProfileEntity profile,
                                 OrganizationEntity organization,
                                 String requestCity,
                                 BigDecimal requestLatitude,
                                 BigDecimal requestLongitude) {
        BigDecimal distance = organization == null ? null : GeoDistanceUtil.distanceKm(requestLatitude, requestLongitude,
                organization.getLatitude(), organization.getLongitude());
        if (distance != null) {
            if (distance.compareTo(bd("5")) <= 0) {
                return BigDecimal.ONE;
            }
            if (distance.compareTo(bd("20")) <= 0) {
                return bd("0.85");
            }
            if (distance.compareTo(bd("50")) <= 0) {
                return bd("0.65");
            }
            if (distance.compareTo(bd("100")) <= 0) {
                return bd("0.40");
            }
            return bd("0.20");
        }
        String userCity = normalizeText(StringUtils.hasText(requestCity) ? requestCity : profile == null ? null : profile.getCity());
        String orgCity = normalizeText(organization == null ? null : organization.getCity());
        if (!StringUtils.hasText(userCity) || !StringUtils.hasText(orgCity)) {
            return bd("0.50");
        }
        return userCity.equals(orgCity) ? BigDecimal.ONE : bd("0.20");
    }

    /**
     * 生成地域便利评分原因
     */
    private String cityReason(UserProfileEntity profile,
                              OrganizationEntity organization,
                              String requestCity,
                              BigDecimal requestLatitude,
                              BigDecimal requestLongitude) {
        BigDecimal distance = organization == null ? null : GeoDistanceUtil.distanceKm(requestLatitude, requestLongitude,
                organization.getLatitude(), organization.getLongitude());
        if (distance != null) {
            return "救助机构距你约" + distance.stripTrailingZeros().toPlainString() + "km";
        }
        String userCity = normalizeText(StringUtils.hasText(requestCity) ? requestCity : profile == null ? null : profile.getCity());
        String orgCity = normalizeText(organization == null ? null : organization.getCity());
        if (!StringUtils.hasText(userCity) || !StringUtils.hasText(orgCity)) {
            return "城市信息不完整，保留中性分";
        }
        return userCity.equals(orgCity) ? "救助机构与你同城" : "救助机构与你不在同一城市";
    }

    /**
     * 计算行为反馈评分
     * <p>
     * 根据用户对该动物的直接行为，以及历史互动动物的特征偏好评分：
     * 直接跳过给0分，直接收藏/申请给高分；
     * 没有直接行为时，从收藏、申请、浏览等行为中抽取物种、体型、活跃度偏好，
     * 再结合跳过行为形成轻量重排分。
     * </p>
     */
    private BigDecimal behaviorScore(AnimalEntity animal,
                                     Collection<UserAnimalInteractionEntity> interactions,
                                     Map<Long, AnimalEntity> interactedAnimalMap) {
        if (CollectionUtils.isEmpty(interactions)) {
            return bd("0.50");
        }
        Set<String> directActions = actionMap(interactions).get(animal.getId());
        if (directActions != null && directActions.contains(ACTION_SKIP)) {
            return BigDecimal.ZERO;
        }
        if (directActions != null && (directActions.contains(ACTION_FAVORITE) || directActions.contains(ACTION_APPLY))) {
            return BigDecimal.ONE;
        }
        if (directActions != null && directActions.contains(ACTION_SHARE)) {
            return bd("0.85");
        }
        if (directActions != null && directActions.contains(ACTION_VIEW)) {
            return bd("0.70");
        }

        BehaviorPreference preference = buildBehaviorPreference(interactions, interactedAnimalMap);
        if (!preference.hasSignals()) {
            return bd("0.50");
        }
        return toScore(preference.matchScore(animal));
    }

    /**
     * 生成行为反馈评分原因
     */
    private String behaviorReason(AnimalEntity animal,
                                  Collection<UserAnimalInteractionEntity> interactions,
                                  Map<Long, AnimalEntity> interactedAnimalMap) {
        if (CollectionUtils.isEmpty(interactions)) {
            return "暂无足够行为数据，使用中性行为分";
        }
        Set<String> directActions = actionMap(interactions).get(animal.getId());
        if (directActions != null && directActions.contains(ACTION_FAVORITE)) {
            return "你收藏过它，保留较高行为反馈分";
        }
        if (directActions != null && directActions.contains(ACTION_APPLY)) {
            return "你申请过相同宠物，保留较高行为反馈分";
        }
        if (directActions != null && directActions.contains(ACTION_SKIP)) {
            return "你曾跳过它，降低推荐分";
        }
        if (directActions != null && directActions.contains(ACTION_SHARE)) {
            return "你分享过它，说明存在较强兴趣";
        }
        if (directActions != null && directActions.contains(ACTION_VIEW)) {
            return "你浏览过它，保留一定行为反馈分";
        }

        BehaviorPreference preference = buildBehaviorPreference(interactions, interactedAnimalMap);
        if (!preference.hasSignals()) {
            return "暂无足够行为特征，使用中性行为分";
        }
        double score = preference.matchScore(animal);
        if (score >= 0.70) {
            return "与你近期关注的宠物特征相近";
        }
        if (score <= 0.40) {
            return "与近期跳过的宠物特征较相似";
        }
        return "结合历史浏览、收藏和跳过行为给予轻量反馈";
    }

    private Map<Long, Set<String>> actionMap(Collection<UserAnimalInteractionEntity> interactions) {
        return interactions.stream()
                .filter(interaction -> interaction.getAnimalId() != null && StringUtils.hasText(interaction.getActionType()))
                .collect(Collectors.groupingBy(UserAnimalInteractionEntity::getAnimalId,
                        Collectors.mapping(UserAnimalInteractionEntity::getActionType, Collectors.toSet())));
    }

    private BehaviorPreference buildBehaviorPreference(Collection<UserAnimalInteractionEntity> interactions,
                                                       Map<Long, AnimalEntity> interactedAnimalMap) {
        BehaviorPreference preference = new BehaviorPreference();
        if (CollectionUtils.isEmpty(interactions) || CollectionUtils.isEmpty(interactedAnimalMap)) {
            return preference;
        }
        for (UserAnimalInteractionEntity interaction : interactions) {
            AnimalEntity interactedAnimal = interactedAnimalMap.get(interaction.getAnimalId());
            if (interactedAnimal == null) {
                continue;
            }
            int weight = behaviorWeight(interaction.getActionType());
            if (weight == 0) {
                continue;
            }
            // 行为偏好只提取稳定特征，避免把临时分数和展示字段混入推荐规则。
            if (ACTION_SKIP.equals(interaction.getActionType())) {
                preference.addNegative(interactedAnimal, weight);
            } else {
                preference.addPositive(interactedAnimal, weight);
            }
        }
        return preference;
    }

    private int behaviorWeight(String actionType) {
        return switch (actionType) {
            case ACTION_APPLY -> 5;
            case ACTION_FAVORITE -> 4;
            case ACTION_SHARE -> 2;
            case ACTION_VIEW -> 1;
            case ACTION_SKIP -> 3;
            default -> 0;
        };
    }

    /**
     * 构建推荐标签
     * <p>
     * 从评分维度中选取原始评分≥0.80的前3个维度，
     * 按加权评分降序排列，转换为中文标签。
     * </p>
     */
    private List<String> buildTags(List<RecommendationScoreItem> items) {
        return items.stream()
                .filter(item -> item.getRawScore().compareTo(bd("0.80")) >= 0)
                .sorted(Comparator.comparing(RecommendationScoreItem::getWeightedScore).reversed())
                .limit(3)
                .map(item -> switch (item.getKey()) {
                    case "species" -> "物种偏好";
                    case "size" -> "体型匹配";
                    case "activity" -> "活跃度匹配";
                    case "careDifficulty" -> "照护适配";
                    case "family" -> "家庭友好";
                    case "company" -> "陪伴适配";
                    case "city" -> "同城便利";
                    case "behavior" -> "行为偏好";
                    default -> item.getName();
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * 构建推荐理由
     * <p>
     * 从评分维度中选取原始评分≥0.80的前3个维度的评分原因，
     * 按加权评分降序排列，拼接为推荐理由。
     * </p>
     */
    private String buildReason(List<RecommendationScoreItem> items) {
        List<String> reasons = items.stream()
                .filter(item -> item.getRawScore().compareTo(bd("0.80")) >= 0)
                .sorted(Comparator.comparing(RecommendationScoreItem::getWeightedScore).reversed())
                .limit(3)
                .map(RecommendationScoreItem::getReason)
                .toList();
        if (reasons.isEmpty()) {
            return "根据你的画像和当前可领养宠物信息生成综合推荐。";
        }
        return String.join("，", reasons) + "。";
    }

    private String normalizeSpecies(String value) {
        String normalized = normalizeText(value);
        if (!StringUtils.hasText(normalized)) {
            return normalized;
        }
        return switch (normalized) {
            case "猫", "cat", "cats" -> "cat";
            case "狗", "犬", "dog", "dogs" -> "dog";
            case "不限", "any", "all" -> "any";
            default -> normalized;
        };
    }

    private String normalizeSize(String value) {
        String normalized = normalizeText(value);
        if (!StringUtils.hasText(normalized)) {
            return normalized;
        }
        return switch (normalized) {
            case "小", "小型", "small" -> "small";
            case "中", "中型", "medium" -> "medium";
            case "大", "大型", "large" -> "large";
            case "不限", "any", "all" -> "any";
            default -> normalized;
        };
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : null;
    }

    private static BigDecimal toScore(double value) {
        return BigDecimal.valueOf(Math.max(0.0, Math.min(1.0, value))).setScale(4, RoundingMode.HALF_UP);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private class BehaviorPreference {

        private final Map<String, Integer> positiveSpecies = new java.util.HashMap<>();
        private final Map<String, Integer> positiveSize = new java.util.HashMap<>();
        private final Map<Integer, Integer> positiveActivity = new java.util.HashMap<>();
        private final Map<String, Integer> negativeSpecies = new java.util.HashMap<>();
        private final Map<String, Integer> negativeSize = new java.util.HashMap<>();
        private final Map<Integer, Integer> negativeActivity = new java.util.HashMap<>();
        private int positiveTotal;
        private int negativeTotal;

        private void addPositive(AnimalEntity animal, int weight) {
            positiveTotal += addFeatureWeights(animal, weight, positiveSpecies, positiveSize, positiveActivity);
        }

        private void addNegative(AnimalEntity animal, int weight) {
            negativeTotal += addFeatureWeights(animal, weight, negativeSpecies, negativeSize, negativeActivity);
        }

        private boolean hasSignals() {
            return positiveTotal > 0 || negativeTotal > 0;
        }

        private double matchScore(AnimalEntity animal) {
            double positiveAffinity = positiveTotal == 0 ? 0 : (double) matchedFeatureWeight(animal, positiveSpecies, positiveSize, positiveActivity) / positiveTotal;
            double negativeAffinity = negativeTotal == 0 ? 0 : (double) matchedFeatureWeight(animal, negativeSpecies, negativeSize, negativeActivity) / negativeTotal;
            return 0.50 + positiveAffinity * 0.35 - negativeAffinity * 0.30;
        }

        private int addFeatureWeights(AnimalEntity animal,
                                      int weight,
                                      Map<String, Integer> speciesMap,
                                      Map<String, Integer> sizeMap,
                                      Map<Integer, Integer> activityMap) {
            int total = 0;
            String species = normalizeSpecies(animal.getSpecies());
            if (StringUtils.hasText(species)) {
                speciesMap.merge(species, weight * 4, Integer::sum);
                total += weight * 4;
            }
            String size = normalizeSize(animal.getSize());
            if (StringUtils.hasText(size)) {
                sizeMap.merge(size, weight * 3, Integer::sum);
                total += weight * 3;
            }
            if (animal.getActivityLevel() != null) {
                activityMap.merge(animal.getActivityLevel(), weight * 2, Integer::sum);
                total += weight * 2;
            }
            return total;
        }

        private int matchedFeatureWeight(AnimalEntity animal,
                                         Map<String, Integer> speciesMap,
                                         Map<String, Integer> sizeMap,
                                         Map<Integer, Integer> activityMap) {
            int matched = 0;
            String species = normalizeSpecies(animal.getSpecies());
            if (StringUtils.hasText(species)) {
                matched += speciesMap.getOrDefault(species, 0);
            }
            String size = normalizeSize(animal.getSize());
            if (StringUtils.hasText(size)) {
                matched += sizeMap.getOrDefault(size, 0);
            }
            if (animal.getActivityLevel() != null) {
                matched += activityMap.getOrDefault(animal.getActivityLevel(), 0);
            }
            return matched;
        }
    }
}
