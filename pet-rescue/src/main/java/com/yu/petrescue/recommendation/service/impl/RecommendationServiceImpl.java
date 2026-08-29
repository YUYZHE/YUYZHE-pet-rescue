package com.yu.petrescue.recommendation.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.common.util.GeoDistanceUtil;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.recommendation.algorithm.CollaborativeFilteringScorer;
import com.yu.petrescue.recommendation.algorithm.RecommendationScore;
import com.yu.petrescue.recommendation.algorithm.RecommendationScoreItem;
import com.yu.petrescue.recommendation.algorithm.RuleBasedRecommendationScorer;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendationExplanationResp;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendedAnimalResp;
import com.yu.petrescue.recommendation.entity.RecommendationResultEntity;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import com.yu.petrescue.recommendation.mapper.RecommendationResultMapper;
import com.yu.petrescue.recommendation.service.RecommendationService;
import com.yu.petrescue.recommendation.service.RecommendationResultService;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * App端推荐服务实现类
 * <p>
 * 提供基于用户画像和行为数据的个性化动物推荐功能。
 * 推荐结果基于规则引擎计算，并通过数据库缓存提升查询性能。
 * </p>
 * <p>
 * <b>推荐流程：</b>
 * 1. 加载用户画像和行为数据
 * 2. 查询所有可领养的动物及其救助机构信息
 * 3. 对每只动物进行多维度评分（物种、体型、活跃度、照护难度等）
 * 4. 将评分结果批量写入数据库缓存
 * 5. 按评分降序返回分页结果
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationServiceImpl implements RecommendationService {

    private static final int ANIMAL_STATUS_ADOPTABLE = 1;
    private static final String MEDIA_TYPE_IMAGE = "image";
    private static final String HYBRID_ALGORITHM_VERSION = "hybrid-rule-cf-v1";
    private static final BigDecimal RULE_SCORE_WEIGHT = BigDecimal.valueOf(0.80);
    private static final BigDecimal COLLABORATIVE_SCORE_WEIGHT = BigDecimal.valueOf(0.20);
    /**
     * 默认缓存有效期（分钟）
     * 推荐结果超过30分钟未更新时，将触发重新计算
     */
    private static final int CACHE_EXPIRE_MINUTES = 30;
    
    /**
     * 活跃的领养申请状态列表（0-待审核, 1-已安排, 2-面试中, 3-试养中, 4-待确认）
     * 处于这些状态的动物将不会出现在推荐结果中，避免重复推荐
     */
    private static final List<Integer> ACTIVE_APPLICATION_STATUSES = List.of(0, 1, 2, 3, 4);

    private final AnimalService animalService;
    private final AnimalMediaService animalMediaService;
    private final OrganizationService organizationService;
    private final UserProfileService userProfileService;
    private final AdoptionApplicationService adoptionApplicationService;
    private final UserAnimalInteractionService userAnimalInteractionService;
    private final RecommendationResultService recommendationResultService;
    private final RecommendationResultMapper recommendationResultMapper;
    private final RuleBasedRecommendationScorer scorer;
    private final CollaborativeFilteringScorer collaborativeFilteringScorer;
    private final ObjectMapper objectMapper;
    private final MinioStorageService minioStorageService;
    private final RecommendationRefreshTask recommendationRefreshTask;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IPage<AppRecommendedAnimalResp> pageRecommendedAnimals(AppRecommendationPageReq req) {
        // 步骤1：获取当前登录用户ID
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 步骤2：根据用户本次请求的城市和定位信息，计算算法版本号
        // 版本号用于区分不同地理位置条件下的推荐结果缓存
        String algorithmVersion = algorithmVersion(req);
        
        // 步骤3：判断是否需要重新计算推荐结果（SYNC=同步重算, ASYNC=异步刷新, SKIP=直接读缓存）
        boolean refresh = Boolean.TRUE.equals(req.getRefresh());
        RecomputeDecision decision = evaluateRecompute(userId, algorithmVersion, refresh);
        if (decision == RecomputeDecision.SYNC) {
            recompute(userId, req, algorithmVersion);
        } else if (decision == RecomputeDecision.ASYNC) {
            recommendationRefreshTask.triggerAsyncRecompute(userId, req, algorithmVersion);
        }

        // 步骤4：从数据库分页查询推荐结果缓存
        // 按评分降序排列，评分越高表示匹配度越高
        Page<RecommendationResultEntity> mpPage = Page.of(req.getPageNo(), req.getPageSize());
        IPage<RecommendationResultEntity> page = recommendationResultService.lambdaQuery()
                .eq(RecommendationResultEntity::getUserId, userId)
                .eq(RecommendationResultEntity::getAlgorithmVersion, algorithmVersion)
                .orderByDesc(RecommendationResultEntity::getScore)
                .orderByDesc(RecommendationResultEntity::getComputedAt)
                .page(mpPage);

        // 步骤5：构建响应分页对象
        Page<AppRecommendedAnimalResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        // 步骤6：批量加载推荐动物关联的详细信息
        // 提取所有动物ID并去重
        List<Long> animalIds = page.getRecords().stream()
                .map(RecommendationResultEntity::getAnimalId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        // 批量查询动物信息（仅查询状态为可领养的动物）
        Map<Long, AnimalEntity> animalMap = animalService.lambdaQuery()
                .in(AnimalEntity::getId, animalIds)
                .eq(AnimalEntity::getStatus, ANIMAL_STATUS_ADOPTABLE)
                .list()
                .stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity()));
        // 加载用户正在进行领养申请的动物ID集合（用于过滤）
        Set<Long> activeApplicationAnimalIds = loadActiveApplicationAnimalIds(userId);
        // 批量加载动物封面图片
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalIds);
        // 批量加载救助机构信息
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(animalMap.values());

        // 步骤7：组装推荐动物响应对象列表
        List<AppRecommendedAnimalResp> records = page.getRecords().stream()
                .map(recommendation -> buildResp(recommendation, animalMap, coverMap, organizationMap, activeApplicationAnimalIds, req))
                .filter(Objects::nonNull)
                .toList();
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppRecommendationExplanationResp getAnimalExplanation(Long animalId, AppRecommendationPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        String algorithmVersion = algorithmVersion(req);
        // 详情页的推荐解释是辅助信息，默认只读已有缓存，避免用户打开详情时触发整批推荐重算。
        if (Boolean.TRUE.equals(req.getRefresh())) {
            recompute(userId, req, algorithmVersion);
        }

        RecommendationResultEntity recommendation = recommendationResultService.lambdaQuery()
                .eq(RecommendationResultEntity::getUserId, userId)
                .eq(RecommendationResultEntity::getAnimalId, animalId)
                .eq(RecommendationResultEntity::getAlgorithmVersion, algorithmVersion)
                .orderByDesc(RecommendationResultEntity::getComputedAt)
                .last("LIMIT 1")
                .one();
        if (recommendation == null) {
            return null;
        }

        AppRecommendationExplanationResp resp = new AppRecommendationExplanationResp();
        resp.setAnimalId(recommendation.getAnimalId());
        resp.setScore(recommendation.getScore());
        resp.setMatchPercent(matchPercent(recommendation.getScore()));
        resp.setReason(recommendation.getReason());
        resp.setTags(extractTags(recommendation.getScoreDetail()));
        resp.setDimensions(extractDimensions(recommendation.getScoreDetail()));
        return resp;
    }

    private enum RecomputeDecision {
        /** 缓存有效，无需重算 */
        SKIP,
        /** 缓存存在但已过期——先返回旧数据，同时触发异步刷新 */
        ASYNC,
        /** 无缓存或用户主动刷新——同步重算 */
        SYNC
    }

    /**
     * 判断是否需要重算以及重算方式。
     * <p>
     * 决策矩阵：
     * <ul>
     *   <li>用户强制刷新 → SYNC（同步重算）</li>
     *   <li>完全无缓存 → SYNC（同步重算，保证首次有结果）</li>
     *   <li>缓存过期或有新用户行为 → ASYNC（先返回旧缓存，后台异步刷新）</li>
     *   <li>缓存新鲜 → SKIP（直接读缓存）</li>
     * </ul>
     */
    private RecomputeDecision evaluateRecompute(Long userId, String algorithmVersion, boolean refresh) {
        if (refresh) {
            return RecomputeDecision.SYNC;
        }

        RecommendationResultEntity latestResult = recommendationResultService.lambdaQuery()
                .eq(RecommendationResultEntity::getUserId, userId)
                .eq(RecommendationResultEntity::getAlgorithmVersion, algorithmVersion)
                .orderByDesc(RecommendationResultEntity::getComputedAt)
                .last("LIMIT 1")
                .one();
        if (latestResult == null || latestResult.getComputedAt() == null) {
            return RecomputeDecision.SYNC;
        }

        boolean expired = latestResult.getComputedAt()
                .isBefore(LocalDateTime.now().minusMinutes(CACHE_EXPIRE_MINUTES));

        boolean hasNewBehavior = false;
        if (!refresh) {
            UserAnimalInteractionEntity latestInteraction = userAnimalInteractionService.lambdaQuery()
                    .eq(UserAnimalInteractionEntity::getUserId, userId)
                    .orderByDesc(UserAnimalInteractionEntity::getCreatedAt)
                    .last("LIMIT 1")
                    .one();
            hasNewBehavior = latestInteraction != null
                    && latestInteraction.getCreatedAt() != null
                    && latestInteraction.getCreatedAt().isAfter(latestResult.getComputedAt());
        }

        if (expired || hasNewBehavior) {
            return RecomputeDecision.ASYNC;
        }
        return RecomputeDecision.SKIP;
    }

    /**
     * 重新计算用户推荐结果
     * <p>
     * 核心业务流程：
     * 1. 清除用户旧的推荐缓存
     * 2. 加载用户画像和行为数据
     * 3. 查询候选动物列表（排除已有领养申请的动物，按城市过滤）
     * 4. 对每只动物进行多维度评分（调用评分引擎）
     * 5. 按评分降序写入数据库缓存
     * </p>
     *
     * @param userId           用户ID
     * @param req              分页请求参数（包含城市、经纬度）
     * @param algorithmVersion 算法版本号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recompute(Long userId, AppRecommendationPageReq req, String algorithmVersion) {
        // 步骤1：加载用户画像信息（可能为null，表示新用户）
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, userId)
                .last("LIMIT 1")
                .one();
        
        // 步骤2：加载用户历史交互行为数据（浏览、收藏、跳过、申请等）
        List<UserAnimalInteractionEntity> interactions = userAnimalInteractionService.lambdaQuery()
                .eq(UserAnimalInteractionEntity::getUserId, userId)
                .list();
        
        // 步骤3：加载用户互动过的动物信息（用于行为重排算法）
        Map<Long, AnimalEntity> interactedAnimalMap = loadInteractedAnimalMap(interactions);
        
        // 步骤4：加载用户正在进行领养申请的动物ID集合
        // 业务规则：已提交申请的动物不再推荐，避免重复推荐
        Set<Long> activeApplicationAnimalIds = loadActiveApplicationAnimalIds(userId);
        
        // 步骤5：按城市过滤救助机构ID
        // 如果指定了城市但找不到对应机构，直接返回空结果
        List<Long> cityOrganizationIds = loadOrganizationIdsByCity(req.getCity());
        if (StringUtils.hasText(req.getCity()) && cityOrganizationIds.isEmpty()) {
            cleanupStaleRecommendationResults(userId, algorithmVersion, Collections.emptyList());
            return;
        }
        
        // 步骤6：查询候选动物列表
        // 过滤条件：
        // - 状态为可领养（status=1）
        // - 排除用户已提交申请的动物
        // - 如果指定城市，只查询该城市救助机构的动物
        List<AnimalEntity> candidates = animalService.lambdaQuery()
                .eq(AnimalEntity::getStatus, ANIMAL_STATUS_ADOPTABLE)
                .notIn(!activeApplicationAnimalIds.isEmpty(), AnimalEntity::getId, activeApplicationAnimalIds)
                .in(!cityOrganizationIds.isEmpty(), AnimalEntity::getOrganizationId, cityOrganizationIds)
                .list();
        if (candidates.isEmpty()) {
            cleanupStaleRecommendationResults(userId, algorithmVersion, Collections.emptyList());
            return;
        }
        
        // 步骤7：批量加载救助机构信息（用于后续评分）
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(candidates);
        List<Long> candidateAnimalIds = candidates.stream()
                .map(AnimalEntity::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, CollaborativeFilteringScorer.CollaborativeScore> collaborativeScoreMap =
                collaborativeFilteringScorer.score(userId, loadAllInteractions(), candidateAnimalIds);
        LocalDateTime now = LocalDateTime.now();

        // 步骤8：对每只候选动物进行多维度评分
        // 评分维度包括：物种偏好、体型偏好、活跃度、照护难度、家庭成员适配、陪伴时间、地域便利、行为反馈、协同过滤
        candidates.stream()
                .map(animal -> toRecommendationResult(userId, animal, organizationMap.get(animal.getOrganizationId()),
                        profile, interactions, interactedAnimalMap, collaborativeScoreMap.get(animal.getId()),
                        now, req, algorithmVersion))
                .sorted(Comparator.comparing(RecommendationResultEntity::getScore).reversed())
                .forEach(recommendationResultMapper::upsert);

        List<Long> refreshedAnimalIds = candidates.stream()
                .map(AnimalEntity::getId)
                .filter(Objects::nonNull)
                .toList();
        cleanupStaleRecommendationResults(userId, algorithmVersion, refreshedAnimalIds);
    }

    /**
     * 清理本次重算后不再属于候选集的旧缓存。
     * <p>
     * 注意不要在重算开始时删除旧缓存：异步刷新时当前请求仍会读取旧结果，
     * 先删会造成短暂空列表。这里先 upsert 新结果，再在同一事务末尾清理旧结果。
     */
    private void cleanupStaleRecommendationResults(Long userId, String algorithmVersion, List<Long> refreshedAnimalIds) {
        if (CollectionUtils.isEmpty(refreshedAnimalIds)) {
            recommendationResultService.lambdaUpdate()
                    .eq(RecommendationResultEntity::getUserId, userId)
                    .eq(RecommendationResultEntity::getAlgorithmVersion, algorithmVersion)
                    .remove();
            return;
        }
        recommendationResultService.lambdaUpdate()
                .eq(RecommendationResultEntity::getUserId, userId)
                .eq(RecommendationResultEntity::getAlgorithmVersion, algorithmVersion)
                .notIn(RecommendationResultEntity::getAnimalId, refreshedAnimalIds)
                .remove();
    }

    /**
     * 将动物信息转换为推荐结果实体
     * <p>
     * 调用评分引擎对动物进行多维度评分，
     * 并将评分结果封装为推荐结果实体对象。
     * </p>
     *
     * @param userId              用户ID
     * @param animal              动物信息
     * @param organization        救助机构信息
     * @param profile             用户画像
     * @param interactions        用户历史交互行为
     * @param interactedAnimalMap 互动过的动物信息
     * @param computedAt          计算时间
     * @param req                 请求参数
     * @param algorithmVersion    算法版本号
     * @return 推荐结果实体
     */
    private RecommendationResultEntity toRecommendationResult(Long userId,
                                                              AnimalEntity animal,
                                                              OrganizationEntity organization,
                                                              UserProfileEntity profile,
                                                              List<UserAnimalInteractionEntity> interactions,
                                                              Map<Long, AnimalEntity> interactedAnimalMap,
                                                              CollaborativeFilteringScorer.CollaborativeScore collaborativeScore,
                                                              LocalDateTime computedAt,
                                                              AppRecommendationPageReq req,
                                                              String algorithmVersion) {
        // 调用评分引擎计算多维度评分（返回0~1之间的分数）
        RecommendationScore score = scorer.score(profile, animal, organization, interactions, interactedAnimalMap,
                req.getCity(), req.getLatitude(), req.getLongitude());
        applyCollaborativeFiltering(score, collaborativeScore);
        
        // 构建推荐结果实体
        RecommendationResultEntity entity = new RecommendationResultEntity();
        entity.setUserId(userId);
        entity.setAnimalId(animal.getId());
        entity.setScore(score.getTotal());  // 总评分
        entity.setAlgorithmVersion(algorithmVersion);
        entity.setComputedAt(computedAt);
        entity.setReason(score.getReason());  // 推荐理由摘要
        entity.setScoreDetail(toJson(score));  // 评分明细（JSON格式）
        return entity;
    }

    /**
     * 融合规则评分与协同过滤评分。
     * <p>
     * 规则分负责冷启动和可解释匹配，协同过滤分负责体现“相似用户也喜欢”的行为信号。
     * 即使协同过滤暂无信号，也保留中性维度，便于前端解释和论文说明算法结构。
     * </p>
     */
    private void applyCollaborativeFiltering(RecommendationScore score,
                                             CollaborativeFilteringScorer.CollaborativeScore collaborativeScore) {
        CollaborativeFilteringScorer.CollaborativeScore normalizedScore =
                collaborativeScore == null
                        ? new CollaborativeFilteringScorer.CollaborativeScore(
                        BigDecimal.valueOf(0.5000).setScale(4, RoundingMode.HALF_UP),
                        false,
                        "暂无足够协同过滤行为数据，使用规则推荐结果",
                        0)
                        : collaborativeScore;

        score.setVersion(HYBRID_ALGORITHM_VERSION);
        BigDecimal ruleTotal = score.getTotal() == null ? BigDecimal.ZERO : score.getTotal();
        score.getItems().forEach(item -> {
            item.setWeight(item.getWeight().multiply(RULE_SCORE_WEIGHT).setScale(4, RoundingMode.HALF_UP));
            item.setWeightedScore(item.getWeightedScore().multiply(RULE_SCORE_WEIGHT).setScale(4, RoundingMode.HALF_UP));
        });

        BigDecimal collaborativeWeightedScore = normalizedScore.score()
                .multiply(COLLABORATIVE_SCORE_WEIGHT)
                .setScale(4, RoundingMode.HALF_UP);
        score.getItems().add(new RecommendationScoreItem(
                "collaborativeFiltering",
                "协同过滤",
                COLLABORATIVE_SCORE_WEIGHT.setScale(4, RoundingMode.HALF_UP),
                normalizedScore.score(),
                collaborativeWeightedScore,
                normalizedScore.reason()
        ));

        BigDecimal total = ruleTotal.multiply(RULE_SCORE_WEIGHT)
                .add(collaborativeWeightedScore)
                .min(BigDecimal.ONE)
                .max(BigDecimal.ZERO)
                .setScale(4, RoundingMode.HALF_UP);
        score.setTotal(total);

        if (normalizedScore.hasSignal() && normalizedScore.score().compareTo(BigDecimal.valueOf(0.6000)) >= 0) {
            if (!score.getTags().contains("协同过滤")) {
                score.getTags().add("协同过滤");
            }
            score.setReason(appendReason(score.getReason(), normalizedScore.reason()));
        }
    }

    private String appendReason(String baseReason, String collaborativeReason) {
        String normalizedBase = StringUtils.hasText(baseReason) ? baseReason.trim() : "根据综合匹配结果生成推荐";
        if (normalizedBase.endsWith("。")) {
            normalizedBase = normalizedBase.substring(0, normalizedBase.length() - 1);
        }
        return normalizedBase + "，" + collaborativeReason + "。";
    }

    /**
     * 加载全站用户行为用于协同过滤。
     * 当前毕设数据量较小，直接读取行为表即可；后续数据量增大时可改为按时间窗口或离线任务预计算。
     */
    private List<UserAnimalInteractionEntity> loadAllInteractions() {
        return userAnimalInteractionService.lambdaQuery().list();
    }

    /**
     * 加载用户互动过的动物信息映射
     * <p>
     * 从用户历史交互行为中提取动物ID，
     * 批量查询这些动物的完整信息，用于行为重排算法。
     * 行为重排需要历史互动动物的稳定特征（物种、体型、活跃度），
     * 单独批量查询以避免逐条评分时产生N+1查询问题。
     * </p>
     *
     * @param interactions 用户历史交互行为列表
     * @return 动物ID到动物实体的映射
     */
    private Map<Long, AnimalEntity> loadInteractedAnimalMap(List<UserAnimalInteractionEntity> interactions) {
        if (CollectionUtils.isEmpty(interactions)) {
            return Collections.emptyMap();
        }
        Set<Long> animalIds = interactions.stream()
                .map(UserAnimalInteractionEntity::getAnimalId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (animalIds.isEmpty()) {
            return Collections.emptyMap();
        }
        // 行为重排需要历史互动动物的稳定特征，单独批量查询以避免逐条评分时产生N+1查询。
        return animalService.lambdaQuery()
                .in(AnimalEntity::getId, animalIds)
                .list()
                .stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity(), (left, right) -> left));
    }

    /**
     * 将评分对象序列化为JSON字符串
     * <p>
     * 用于存储评分明细到数据库的score_detail字段，
     * 包含各维度得分、权重、推荐理由等详细信息。
     * </p>
     *
     * @param score 评分对象
     * @return JSON字符串，序列化失败时返回null
     */
    private String toJson(RecommendationScore score) {
        try {
            return objectMapper.writeValueAsString(score);
        } catch (JsonProcessingException ex) {
            log.warn("Recommendation score detail serialization failed, version={}", score.getVersion(), ex);
            return null;
        }
    }

    /**
     * 加载用户正在进行领养申请的动物ID集合
     * <p>
     * 业务规则：用户已提交领养申请且申请处于活跃状态的动物，
     * 不再出现在推荐列表中，避免重复推荐造成用户困扰。
     * 活跃状态包括：待审核(0)、已安排(1)、面试中(2)、试养中(3)、待确认(4)
     * </p>
     *
     * @param userId 用户ID
     * @return 活跃申请对应的动物ID集合
     */
    private Set<Long> loadActiveApplicationAnimalIds(Long userId) {
        return adoptionApplicationService.lambdaQuery()
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .in(AdoptionApplicationEntity::getCurrentStatus, ACTIVE_APPLICATION_STATUSES)
                .list()
                .stream()
                .map(AdoptionApplicationEntity::getAnimalId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * 批量加载动物封面图片
     * <p>
     * 查询动物的图片类型媒体资源，按封面标记和上传时间排序，
     * 每个动物只取第一张图片作为封面。
     * 使用LinkedHashMap保持插入顺序，确保结果可预测。
     * </p>
     *
     * @param animalIds 动物ID列表
     * @return 动物ID到封面媒体实体的映射
     */
    private Map<Long, AnimalMediaEntity> loadCoverMap(List<Long> animalIds) {
        if (CollectionUtils.isEmpty(animalIds)) {
            return Collections.emptyMap();
        }
        Map<Long, AnimalMediaEntity> coverMap = new LinkedHashMap<>();
        animalMediaService.lambdaQuery()
                .in(AnimalMediaEntity::getAnimalId, animalIds)
                .eq(AnimalMediaEntity::getMediaType, MEDIA_TYPE_IMAGE)
                .orderByDesc(AnimalMediaEntity::getIsCover)  // 优先选择标记为封面的图片
                .orderByDesc(AnimalMediaEntity::getUploadedAt)  // 其次按上传时间倒序
                .list()
                .forEach(media -> coverMap.putIfAbsent(media.getAnimalId(), media));  // 每个动物只取第一张
        return coverMap;
    }

    /**
     * 批量加载救助机构信息
     * <p>
     * 从动物列表中提取机构ID集合，批量查询机构信息。
     * 用于后续构建响应时填充机构名称和城市信息。
     * </p>
     *
     * @param animals 动物实体集合
     * @return 机构ID到机构实体的映射
     */
    private Map<Long, OrganizationEntity> loadOrganizationMap(Collection<AnimalEntity> animals) {
        if (CollectionUtils.isEmpty(animals)) {
            return Collections.emptyMap();
        }
        Set<Long> organizationIds = animals.stream()
                .map(AnimalEntity::getOrganizationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(organizationIds)) {
            return Collections.emptyMap();
        }
        return organizationService.lambdaQuery()
                .in(OrganizationEntity::getId, organizationIds)
                .list()
                .stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));
    }

    /**
     * 构建推荐动物响应对象
     * <p>
     * 将推荐结果实体、动物信息、机构信息、封面图片等数据
     * 组装为前端展示所需的响应对象。
     * </p>
     *
     * @param recommendation          推荐结果实体
     * @param animalMap               动物信息映射
     * @param coverMap                封面图片映射
     * @param organizationMap         救助机构映射
     * @param activeApplicationAnimalIds 活跃申请的动物ID集合
     * @param req                     请求参数
     * @return 推荐动物响应对象，如果动物不存在或已有申请则返回null
     */
    private AppRecommendedAnimalResp buildResp(RecommendationResultEntity recommendation,
                                               Map<Long, AnimalEntity> animalMap,
                                               Map<Long, AnimalMediaEntity> coverMap,
                                               Map<Long, OrganizationEntity> organizationMap,
                                               Set<Long> activeApplicationAnimalIds,
                                               AppRecommendationPageReq req) {
        // 获取动物信息，如果动物不存在或已被领养，则过滤掉
        AnimalEntity animal = animalMap.get(recommendation.getAnimalId());
        if (animal == null || activeApplicationAnimalIds.contains(animal.getId())) {
            return null;
        }
        
        // 获取救助机构信息
        OrganizationEntity organization = organizationMap.get(animal.getOrganizationId());
        
        // 构建响应对象
        AppRecommendedAnimalResp resp = new AppRecommendedAnimalResp();
        resp.setAnimalId(animal.getId());
        resp.setName(animal.getName());
        resp.setSpecies(animal.getSpecies());
        resp.setBreed(animal.getBreed());
        resp.setGender(animal.getGender());
        resp.setAgeText(ageText(animal.getBirthDate()));  // 计算年龄描述
        resp.setSize(animal.getSize());
        resp.setStatus(animal.getStatus());
        resp.setStatusText("等待领养");
        resp.setOrganizationId(animal.getOrganizationId());
        resp.setOrganizationName(organization == null ? null : organization.getName());
        resp.setCity(organization == null ? null : organization.getCity());
        resp.setDistanceKm(distanceKm(req, organization));  // 计算与用户的距离
        resp.setCoverUrl(resolveMediaUrl(coverMap.get(animal.getId())));  // 解析封面图片URL
        resp.setScore(recommendation.getScore());  // 推荐评分
        resp.setMatchPercent(matchPercent(recommendation.getScore()));  // 匹配度百分比
        resp.setReason(recommendation.getReason());  // 推荐理由
        resp.setTags(extractTags(recommendation.getScoreDetail()));  // 提取匹配标签
        return resp;
    }

    /**
     * 将评分转换为匹配度百分比
     * <p>
     * 评分范围0~1，乘以100后四舍五入得到0~100的整数百分比。
     * </p>
     *
     * @param score 推荐评分（0~1）
     * @return 匹配度百分比（0~100）
     */
    private Integer matchPercent(BigDecimal score) {
        if (score == null) {
            return 0;
        }
        return score.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /**
     * 从评分明细JSON中提取匹配标签列表
     * <p>
     * 解析评分明细JSON，提取tags字段作为匹配标签。
     * 标签由评分引擎根据高评分维度生成，如"物种偏好"、"同城便利"等。
     * 解析失败时返回空列表，不影响主流程。
     * </p>
     *
     * @param scoreDetail 评分明细JSON
     * @return 匹配标签列表
     */
    @SuppressWarnings("unchecked")
    private List<String> extractTags(String scoreDetail) {
        if (!StringUtils.hasText(scoreDetail)) {
            return Collections.emptyList();
        }
        try {
            Map<String, Object> detail = objectMapper.readValue(scoreDetail, Map.class);
            Object tags = detail.get("tags");
            if (tags instanceof List<?> list) {
                return list.stream().filter(String.class::isInstance).map(String.class::cast).toList();
            }
        } catch (JsonProcessingException ex) {
            log.debug("Recommendation score detail parse failed: {}", scoreDetail);
        }
        return Collections.emptyList();
    }

    private List<AppRecommendationExplanationResp.Dimension> extractDimensions(String scoreDetail) {
        if (!StringUtils.hasText(scoreDetail)) {
            return Collections.emptyList();
        }
        try {
            RecommendationScore score = objectMapper.readValue(scoreDetail, RecommendationScore.class);
            if (CollectionUtils.isEmpty(score.getItems())) {
                return Collections.emptyList();
            }
            return score.getItems().stream()
                    .filter(item -> item.getRawScore() != null && StringUtils.hasText(item.getReason()))
                    .sorted(Comparator.comparing(RecommendationScoreItem::getWeightedScore,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .limit(4)
                    .map(this::toDimension)
                    .toList();
        } catch (JsonProcessingException ex) {
            log.debug("Recommendation score dimensions parse failed: {}", scoreDetail);
            return Collections.emptyList();
        }
    }

    private AppRecommendationExplanationResp.Dimension toDimension(RecommendationScoreItem item) {
        AppRecommendationExplanationResp.Dimension dimension = new AppRecommendationExplanationResp.Dimension();
        dimension.setKey(item.getKey());
        dimension.setName(item.getName());
        dimension.setMatchPercent(matchPercent(item.getRawScore()));
        dimension.setReason(item.getReason());
        return dimension;
    }

    /**
     * 计算动物年龄描述文本
     * <p>
     * 根据出生日期计算年龄：
     * - 超过1岁：显示"X岁"
     * - 不足1岁：显示"X个月"（最少显示1个月）
     * </p>
     *
     * @param birthDate 出生日期
     * @return 年龄描述文本，如"2岁"、"6个月"
     */
    private String ageText(LocalDate birthDate) {
        if (birthDate == null) {
            return null;
        }
        Period period = Period.between(birthDate, LocalDate.now());
        if (period.getYears() > 0) {
            return period.getYears() + "岁";
        }
        int months = Math.max(period.getMonths(), 1);
        return months + "个月";
    }

    /**
     * 解析动物封面图片URL
     * <p>
     * 处理两种URL格式：
     * 1. HTTP/HTTPS链接：直接返回
     * 2. MinIO对象存储路径：生成24小时有效的预签名URL
     * </p>
     *
     * @param media 动物媒体实体
     * @return 封面图片URL，解析失败时返回null
     */
    private String resolveMediaUrl(AnimalMediaEntity media) {
        if (media == null || !StringUtils.hasText(media.getMediaUrl())) {
            return null;
        }
        String mediaUrl = media.getMediaUrl();
        if (isHttpUrl(mediaUrl)) {
            return mediaUrl;
        }
        try {
            return minioStorageService.getPresignedUrl(mediaUrl, 24);
        } catch (RuntimeException ex) {
            log.warn("Recommended animal cover url generation failed, mediaId={}, objectName={}", media.getId(), mediaUrl);
            return null;
        }
    }

    /**
     * 判断字符串是否为HTTP/HTTPS URL
     *
     * @param value 待判断的字符串
     * @return true-是HTTP URL, false-不是
     */
    private boolean isHttpUrl(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("http://") || normalized.startsWith("https://");
    }

    /**
     * 按城市名称查询救助机构ID列表
     * <p>
     * 使用模糊匹配查询城市名称，并只返回状态正常的机构。
     * </p>
     *
     * @param city 城市名称
     * @return 救助机构ID列表
     */
    private List<Long> loadOrganizationIdsByCity(String city) {
        if (!StringUtils.hasText(city)) {
            return Collections.emptyList();
        }
        return organizationService.lambdaQuery()
                .like(OrganizationEntity::getCity, city.trim())
                .eq(OrganizationEntity::getStatus, 1)  // 只查询状态正常的机构
                .list()
                .stream()
                .map(OrganizationEntity::getId)
                .toList();
    }

    /**
     * 计算用户与救助机构之间的距离
     * <p>
     * 基于用户本次请求的经纬度和机构经纬度，
     * 使用Haversine公式计算球面距离（单位：公里）。
     * </p>
     *
     * @param req          请求参数（包含用户经纬度）
     * @param organization 救助机构
     * @return 距离（公里），信息不全时返回null
     */
    private BigDecimal distanceKm(AppRecommendationPageReq req, OrganizationEntity organization) {
        if (organization == null) {
            return null;
        }
        return GeoDistanceUtil.distanceKm(req.getLatitude(), req.getLongitude(),
                organization.getLatitude(), organization.getLongitude());
    }

    /**
     * 计算推荐算法版本号
     * <p>
     * 版本号格式用于区分不同地理位置条件下的推荐缓存：
     * - 有经纬度：hybrid-rule-cf-v1:g:纬度:经度
     * - 有城市名：hybrid-rule-cf-v1:c:城市名（城市名超过20字符时使用hashCode）
     * - 无位置信息：hybrid-rule-cf-v1（基础版本号）
     * </p>
     * <p>
     * 业务意义：用户在城市A和城市B看到的推荐结果应该不同，
     * 因为地域便利维度评分会因距离而异。通过版本号区分缓存，
     * 避免用户在不同位置看到错误的推荐结果。
     * </p>
     *
     * @param req 请求参数
     * @return 算法版本号
     */
    private String algorithmVersion(AppRecommendationPageReq req) {
        if (GeoDistanceUtil.hasCoordinate(req.getLatitude(), req.getLongitude())) {
            return String.format(Locale.ROOT, "%s:g:%.2f:%.2f",
                    HYBRID_ALGORITHM_VERSION,
                    req.getLatitude().doubleValue(),
                    req.getLongitude().doubleValue());
        }
        if (StringUtils.hasText(req.getCity())) {
            String city = req.getCity().trim();
            String suffix = city.length() <= 20 ? city : Integer.toHexString(city.hashCode());
            return HYBRID_ALGORITHM_VERSION + ":c:" + suffix;
        }
        return HYBRID_ALGORITHM_VERSION;
    }
}
