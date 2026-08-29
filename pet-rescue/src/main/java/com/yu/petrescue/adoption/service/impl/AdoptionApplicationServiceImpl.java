package com.yu.petrescue.adoption.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.adoption.convert.AppAdoptionRecordConvert;
import com.yu.petrescue.adoption.dto.req.AppAdoptionAgreementSignReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionApplyReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionCheckinReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionRecordPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionStatusUpdateReq;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionActiveResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionApplyResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionRecordResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionRecordResp;
import com.yu.petrescue.adoption.entity.AdoptionAgreementEntity;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;
import com.yu.petrescue.adoption.entity.AdoptionHistoryEntity;
import com.yu.petrescue.adoption.entity.AdoptionTrialEntity;
import com.yu.petrescue.adoption.mapper.AdoptionApplicationMapper;
import com.yu.petrescue.adoption.service.AdoptionAgreementService;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.adoption.service.AdoptionCheckinService;
import com.yu.petrescue.adoption.service.AdoptionHistoryService;
import com.yu.petrescue.adoption.service.AdoptionTrialService;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.service.UserService;
import com.yu.petrescue.user.service.UserProfileService;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import org.springframework.context.annotation.Lazy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static com.yu.petrescue.recommendation.service.UserAnimalInteractionService.ACTION_APPLY;

/**
 * 领养申请统一服务实现。
 */
@Service
public class AdoptionApplicationServiceImpl extends ServiceImpl<AdoptionApplicationMapper, AdoptionApplicationEntity>
        implements AdoptionApplicationService {

    // ==================== 动物状态常量 ====================
    private static final int ANIMAL_STATUS_ADOPTABLE = 1;
    private static final int ANIMAL_STATUS_RESERVED = 2;
    private static final int ANIMAL_STATUS_TRIAL = 3;
    private static final int ANIMAL_STATUS_ADOPTED = 4;

    // ==================== 申请状态常量 ====================
    private static final int STATUS_PENDING_REVIEW = 0;
    private static final int STATUS_SCHEDULED = 1;
    private static final int STATUS_INTERVIEW = 2;
    private static final int STATUS_TRIAL = 3;
    private static final int STATUS_PENDING_CONFIRM = 4;
    private static final int STATUS_APPROVED = 5;
    private static final int STATUS_REJECTED = 6;
    private static final int STATUS_CANCELLED = 7;

    // ==================== 协议状态常量 ====================
    private static final int AGREEMENT_SIGNED = 1;

    // ==================== 业务过滤集合 ====================
    private static final List<Integer> USER_CANCELLABLE_STATUSES = List.of(0, 1);
    private static final List<Integer> USER_CHECKIN_STATUSES = List.of(STATUS_TRIAL, STATUS_APPROVED);
    private static final List<Integer> ACTIVE_APPLICATION_STATUSES = List.of(0, 1, 2, 3, 4);
    private static final String MEDIA_TYPE_IMAGE = "image";

    // ==================== 机构端状态流转规则 ====================
    private static final Map<Integer, List<Integer>> ALLOWED_TRANSITIONS = Map.of(
            0, List.of(STATUS_SCHEDULED, STATUS_REJECTED),
            1, List.of(STATUS_INTERVIEW, STATUS_CANCELLED),
            2, List.of(STATUS_TRIAL, STATUS_REJECTED),
            3, List.of(STATUS_PENDING_CONFIRM, STATUS_REJECTED),
            4, List.of(STATUS_APPROVED, STATUS_CANCELLED)
    );

    // ==================== 依赖注入 ====================
    private final AnimalService animalService;
    private final AnimalMediaService animalMediaService;
    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;
    private final AdoptionHistoryService adoptionHistoryService;
    private final AdoptionTrialService adoptionTrialService;
    private final AdoptionAgreementService adoptionAgreementService;
    private final AdoptionCheckinService adoptionCheckinService;
    private final com.yu.petrescue.adoption.mapper.AdoptionCheckinMapper adoptionCheckinMapper;
    private final UserAnimalInteractionService userAnimalInteractionService;
    private final com.yu.petrescue.user.service.UserService userService;
    private final UserProfileService userProfileService;
    private final AppAdoptionRecordConvert appAdoptionRecordConvert;
    private final ObjectMapper objectMapper;

    public AdoptionApplicationServiceImpl(AnimalService animalService,
                                          AnimalMediaService animalMediaService,
                                          OrganizationService organizationService,
                                          OrganizationAdminService organizationAdminService,
                                          AdoptionHistoryService adoptionHistoryService,
                                          AdoptionTrialService adoptionTrialService,
                                          AdoptionAgreementService adoptionAgreementService,
                                          AdoptionCheckinService adoptionCheckinService,
                                          com.yu.petrescue.adoption.mapper.AdoptionCheckinMapper adoptionCheckinMapper,
                                          @Lazy UserAnimalInteractionService userAnimalInteractionService,
                                          UserService userService,
                                          UserProfileService userProfileService,
                                          AppAdoptionRecordConvert appAdoptionRecordConvert,
                                          ObjectMapper objectMapper) {
        this.animalService = animalService;
        this.animalMediaService = animalMediaService;
        this.organizationService = organizationService;
        this.organizationAdminService = organizationAdminService;
        this.adoptionHistoryService = adoptionHistoryService;
        this.adoptionTrialService = adoptionTrialService;
        this.adoptionAgreementService = adoptionAgreementService;
        this.adoptionCheckinService = adoptionCheckinService;
        this.adoptionCheckinMapper = adoptionCheckinMapper;
        this.userAnimalInteractionService = userAnimalInteractionService;
        this.userService = userService;
        this.userProfileService = userProfileService;
        this.appAdoptionRecordConvert = appAdoptionRecordConvert;
        this.objectMapper = objectMapper;
    }

    // ==================== 用户端方法实现 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppAdoptionApplyResp apply(Long userId, AppAdoptionApplyReq req) {
        AnimalEntity animal = animalService.lambdaQuery()
                .eq(AnimalEntity::getId, req.getAnimalId())
                .last("FOR UPDATE")
                .one();
        if (animal == null) {
            throw invalidParamException("动物不存在");
        }
        if (!Integer.valueOf(ANIMAL_STATUS_ADOPTABLE).equals(animal.getStatus())) {
            throw invalidParamException("该动物当前不可申请领养");
        }

        AdoptionApplicationEntity existing = lambdaQuery()
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .eq(AdoptionApplicationEntity::getAnimalId, req.getAnimalId())
                .in(AdoptionApplicationEntity::getCurrentStatus, ACTIVE_APPLICATION_STATUSES)
                .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                .last("LIMIT 1")
                .one();
        if (existing != null) {
            userAnimalInteractionService.recordAction(animal.getId(), ACTION_APPLY);
            return toApplyResp(existing, true);
        }

        LocalDateTime now = LocalDateTime.now();
        AdoptionApplicationEntity application = new AdoptionApplicationEntity();
        application.setUserId(userId);
        application.setAnimalId(animal.getId());
        application.setOrganizationId(animal.getOrganizationId());
        application.setMatchScore(calculateMatchScore(userId, animal));
        application.setCurrentStatus(STATUS_PENDING_REVIEW);
        application.setApplyNote(StringUtils.hasText(req.getApplyNote()) ? req.getApplyNote().trim() : null);
        application.setApplyAt(now);
        application.setUpdatedAt(now);
        save(application);

        AdoptionHistoryEntity history = new AdoptionHistoryEntity();
        history.setApplicationId(application.getId());
        history.setFromStatus(null);
        history.setToStatus(STATUS_PENDING_REVIEW);
        history.setOperatorId(userId);
        history.setOperationNote("用户提交领养申请");
        history.setOperationAt(now);
        adoptionHistoryService.save(history);
        userAnimalInteractionService.recordAction(animal.getId(), ACTION_APPLY);

        return toApplyResp(application, false);
    }

    private BigDecimal calculateMatchScore(Long userId, AnimalEntity animal) {
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, userId)
                .last("LIMIT 1")
                .one();
        if (profile == null) {
            return BigDecimal.valueOf(0.5000).setScale(4, RoundingMode.HALF_UP);
        }

        BigDecimal score = BigDecimal.valueOf(0.45);
        score = score.add(matchText(profile.getPreferredSpecies(), animal.getSpecies(), BigDecimal.valueOf(0.20)));
        score = score.add(matchText(profile.getPreferredSize(), animal.getSize(), BigDecimal.valueOf(0.15)));
        score = score.add(matchLevel(profile.getActivityLevel(), animal.getActivityLevel(), BigDecimal.valueOf(0.08)));
        score = score.add(matchCareDifficulty(profile, animal, BigDecimal.valueOf(0.07)));
        score = score.add(matchFamily(profile, animal, BigDecimal.valueOf(0.05)));
        return score.max(BigDecimal.ZERO).min(BigDecimal.ONE).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal matchText(String preferred, String actual, BigDecimal weight) {
        if (!StringUtils.hasText(preferred) || !StringUtils.hasText(actual) || "any".equalsIgnoreCase(preferred.trim())) {
            return weight.multiply(BigDecimal.valueOf(0.6));
        }
        String normalizedPreferred = preferred.trim().toLowerCase(Locale.ROOT);
        String normalizedActual = actual.trim().toLowerCase(Locale.ROOT);
        boolean matched = normalizedPreferred.equals(normalizedActual)
                || ("cat".equals(normalizedPreferred) && "猫".equals(actual.trim()))
                || ("dog".equals(normalizedPreferred) && "狗".equals(actual.trim()));
        return matched ? weight : weight.multiply(BigDecimal.valueOf(0.2));
    }

    private BigDecimal matchLevel(Integer userLevel, Integer animalLevel, BigDecimal weight) {
        if (userLevel == null || animalLevel == null) {
            return weight.multiply(BigDecimal.valueOf(0.6));
        }
        int diff = Math.abs(userLevel - animalLevel);
        if (diff == 0) {
            return weight;
        }
        if (diff == 1) {
            return weight.multiply(BigDecimal.valueOf(0.6));
        }
        return weight.multiply(BigDecimal.valueOf(0.25));
    }

    private BigDecimal matchCareDifficulty(UserProfileEntity profile, AnimalEntity animal, BigDecimal weight) {
        if (profile.getPetExperienceLevel() == null || animal.getCareDifficulty() == null) {
            return weight.multiply(BigDecimal.valueOf(0.6));
        }
        return profile.getPetExperienceLevel() >= animal.getCareDifficulty()
                ? weight
                : weight.multiply(BigDecimal.valueOf(0.35));
    }

    private BigDecimal matchFamily(UserProfileEntity profile, AnimalEntity animal, BigDecimal weight) {
        BigDecimal score = weight.multiply(BigDecimal.valueOf(0.6));
        if (Integer.valueOf(1).equals(profile.getHasChildren())) {
            score = score.add(Integer.valueOf(1).equals(animal.getGoodWithChildren())
                    ? weight.multiply(BigDecimal.valueOf(0.2))
                    : weight.multiply(BigDecimal.valueOf(-0.2)));
        }
        if (Integer.valueOf(1).equals(profile.getHasElderly())) {
            score = score.add(Integer.valueOf(1).equals(animal.getGoodWithElderly())
                    ? weight.multiply(BigDecimal.valueOf(0.2))
                    : weight.multiply(BigDecimal.valueOf(-0.2)));
        }
        return score.max(BigDecimal.ZERO);
    }

    @Override
    public IPage<AppAdoptionRecordResp> page(Long userId, AppAdoptionRecordPageReq req) {
        IPage<AdoptionApplicationEntity> page = lambdaQuery()
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .in(!statusFilter(req).isEmpty(), AdoptionApplicationEntity::getCurrentStatus, statusFilter(req))
                .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<AppAdoptionRecordResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        List<Long> applicationIds = page.getRecords().stream().map(AdoptionApplicationEntity::getId).toList();
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(page.getRecords());
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(page.getRecords());
        Map<Long, UserEntity> userMap = loadUserMap(page.getRecords());
        Map<Long, AdoptionTrialEntity> trialMap = loadTrialMap(applicationIds);
        Map<Long, AdoptionAgreementEntity> agreementMap = loadAgreementMap(applicationIds);
        Map<Long, Long> checkinCountMap = loadCheckinCountMap(applicationIds);

        result.setRecords(page.getRecords().stream()
                .map(application -> appAdoptionRecordConvert.toRecordResp(application, animalMap, coverMap,
                        organizationMap, userMap, trialMap, agreementMap, checkinCountMap))
                .toList());
        return result;
    }

    @Override
    public AppAdoptionActiveResp activeByAnimal(Long userId, Long animalId) {
        if (animalId == null || animalId <= 0) {
            throw invalidParamException("animalId must be greater than 0");
        }
        AdoptionApplicationEntity application = lambdaQuery()
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .eq(AdoptionApplicationEntity::getAnimalId, animalId)
                .in(AdoptionApplicationEntity::getCurrentStatus, ACTIVE_APPLICATION_STATUSES)
                .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                .last("LIMIT 1")
                .one();
        if (application == null) {
            AppAdoptionActiveResp resp = new AppAdoptionActiveResp();
            resp.setAnimalId(animalId);
            resp.setActive(false);
            return resp;
        }
        return toActiveResp(application);
    }

    @Override
    public AppAdoptionDetailResp detail(Long userId, Long applicationId) {
        if (applicationId == null || applicationId <= 0) {
            throw invalidParamException("applicationId must be greater than 0");
        }
        AdoptionApplicationEntity application = lambdaQuery()
                .eq(AdoptionApplicationEntity::getId, applicationId)
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .one();
        if (application == null) {
            throw invalidParamException("Adoption application not found");
        }
        return toDetail(application);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppAdoptionDetailResp cancel(Long userId, Long applicationId) {
        if (applicationId == null || applicationId <= 0) {
            throw invalidParamException("applicationId must be greater than 0");
        }
        AdoptionApplicationEntity application = lambdaQuery()
                .eq(AdoptionApplicationEntity::getId, applicationId)
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .last("FOR UPDATE")
                .one();
        if (application == null) {
            throw invalidParamException("Adoption application not found");
        }
        if (!USER_CANCELLABLE_STATUSES.contains(application.getCurrentStatus())) {
            throw invalidParamException("当前状态不可取消，请联系救助机构处理");
        }

        Integer fromStatus = application.getCurrentStatus();
        LocalDateTime now = LocalDateTime.now();
        application.setCurrentStatus(STATUS_CANCELLED);
        application.setUpdatedAt(now);
        updateById(application);

        syncAnimalStatus(application, STATUS_CANCELLED);

        AdoptionHistoryEntity history = new AdoptionHistoryEntity();
        history.setApplicationId(application.getId());
        history.setFromStatus(fromStatus);
        history.setToStatus(STATUS_CANCELLED);
        history.setOperatorId(userId);
        history.setOperationNote("用户取消领养申请");
        history.setOperationAt(now);
        adoptionHistoryService.save(history);

        return detail(userId, applicationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppAdoptionDetailResp createCheckin(Long userId, Long applicationId, AppAdoptionCheckinReq req) {
        AdoptionApplicationEntity application = loadOwnedApplicationForUpdate(userId, applicationId);
        if (!USER_CHECKIN_STATUSES.contains(application.getCurrentStatus())) {
            throw invalidParamException("当前阶段不能提交回访打卡");
        }
        List<String> photoUrls = normalizeMediaUrls(req.getPhotoUrl(), req.getPhotoUrls());
        List<String> videoUrls = normalizeMediaUrls(req.getVideoUrl(), req.getVideoUrls());
        if (!StringUtils.hasText(req.getContentText())
                && photoUrls.isEmpty()
                && videoUrls.isEmpty()) {
            throw invalidParamException("请至少填写文字、照片或视频中的一项");
        }

        LocalDateTime now = LocalDateTime.now();
        AdoptionCheckinEntity checkin = new AdoptionCheckinEntity();
        checkin.setApplicationId(application.getId());
        checkin.setCheckAt(now);
        checkin.setContentText(trimToNull(req.getContentText()));
        checkin.setPhotoUrl(serializeMediaUrls(photoUrls));
        checkin.setVideoUrl(serializeMediaUrls(videoUrls));
        checkin.setRating(req.getRating());
        checkin.setRemark("用户提交回访打卡");
        checkin.setCreatedAt(now);
        checkin.setUpdatedAt(now);
        adoptionCheckinService.save(checkin);

        return detail(userId, applicationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppAdoptionDetailResp signAgreement(Long userId, Long applicationId, AppAdoptionAgreementSignReq req) {
        AdoptionApplicationEntity application = loadOwnedApplicationForUpdate(userId, applicationId);
        if (!Integer.valueOf(STATUS_PENDING_CONFIRM).equals(application.getCurrentStatus())) {
            throw invalidParamException("当前阶段不能签署领养协议");
        }

        AdoptionAgreementEntity agreement = adoptionAgreementService.lambdaQuery()
                .eq(AdoptionAgreementEntity::getApplicationId, applicationId)
                .orderByDesc(AdoptionAgreementEntity::getCreatedAt)
                .last("LIMIT 1")
                .one();
        if (agreement == null) {
            throw invalidParamException("协议尚未生成，请等待救助机构确认");
        }
        if (Integer.valueOf(AGREEMENT_SIGNED).equals(agreement.getSignStatus())) {
            return detail(userId, applicationId);
        }

        LocalDateTime now = LocalDateTime.now();
        agreement.setUserSignature(req.getSignature().trim());
        agreement.setSignStatus(AGREEMENT_SIGNED);
        agreement.setSignedAt(now);
        agreement.setUpdatedAt(now);
        adoptionAgreementService.updateById(agreement);

        AdoptionHistoryEntity history = new AdoptionHistoryEntity();
        history.setApplicationId(application.getId());
        history.setFromStatus(application.getCurrentStatus());
        history.setToStatus(application.getCurrentStatus());
        history.setOperatorId(userId);
        history.setOperationNote("用户签署领养协议");
        history.setOperationAt(now);
        adoptionHistoryService.save(history);

        return detail(userId, applicationId);
    }

    // ==================== 机构端方法实现 ====================

    @Override
    public IPage<OrgAdoptionRecordResp> orgPage(Long operatorId, OrgAdoptionPageReq req) {
        if (req.getOrganizationId() == null || req.getOrganizationId() <= 0) {
            throw invalidParamException("organizationId must be greater than 0");
        }
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        IPage<AdoptionApplicationEntity> page = lambdaQuery()
                .eq(AdoptionApplicationEntity::getOrganizationId, req.getOrganizationId())
                .eq(req.getStatus() != null, AdoptionApplicationEntity::getCurrentStatus, req.getStatus())
                .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<OrgAdoptionRecordResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        result.setRecords(toRecordList(page.getRecords()).stream()
                .map(this::toOrgRecord)
                .toList());
        return result;
    }

    @Override
    public OrgAdoptionDetailResp orgDetail(Long operatorId, Long organizationId, Long applicationId) {
        checkOrganizationAccess(operatorId, organizationId);
        AdoptionApplicationEntity application = getApplicationForOrganization(organizationId, applicationId, false);
        return toOrgDetail(toDetail(application));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgAdoptionDetailResp orgUpdateStatus(Long operatorId, Long applicationId, OrgAdoptionStatusUpdateReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        AdoptionApplicationEntity application = getApplicationForOrganization(req.getOrganizationId(), applicationId, true);
        Integer fromStatus = application.getCurrentStatus();
        validateTransition(fromStatus, req.getTargetStatus());

        LocalDateTime now = LocalDateTime.now();
        application.setCurrentStatus(req.getTargetStatus());
        application.setUpdatedAt(now);
        updateById(application);

        maintainStageData(application, req, now);
        syncAnimalStatus(application, req.getTargetStatus());
        saveHistory(operatorId, application.getId(), fromStatus, req.getTargetStatus(), req.getOperationNote(), now);
        return toOrgDetail(toDetail(application));
    }

    // ==================== 机构端私有方法 ====================

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw invalidParamException("无权管理该机构的领养申请");
        }
    }

    private AdoptionApplicationEntity getApplicationForOrganization(Long organizationId,
                                                                    Long applicationId,
                                                                    boolean forUpdate) {
        if (organizationId == null || organizationId <= 0 || applicationId == null || applicationId <= 0) {
            throw invalidParamException("Invalid organizationId or applicationId");
        }
        var query = lambdaQuery()
                .eq(AdoptionApplicationEntity::getId, applicationId)
                .eq(AdoptionApplicationEntity::getOrganizationId, organizationId);
        if (forUpdate) {
            query.last("FOR UPDATE");
        }
        AdoptionApplicationEntity application = query.one();
        if (application == null) {
            throw invalidParamException("Adoption application not found");
        }
        return application;
    }

    private void validateTransition(Integer fromStatus, Integer targetStatus) {
        if (targetStatus == null) {
            throw invalidParamException("targetStatus cannot be null");
        }
        List<Integer> allowedTargets = ALLOWED_TRANSITIONS.getOrDefault(fromStatus, Collections.emptyList());
        if (!allowedTargets.contains(targetStatus)) {
            throw invalidParamException("Invalid adoption status transition: {} -> {}", fromStatus, targetStatus);
        }
    }

    private void maintainStageData(AdoptionApplicationEntity application,
                                   OrgAdoptionStatusUpdateReq req,
                                   LocalDateTime now) {
        if (Objects.equals(req.getTargetStatus(), STATUS_TRIAL)) {
            upsertTrial(application.getId(), req, now);
        }
        if (Objects.equals(req.getTargetStatus(), STATUS_PENDING_CONFIRM)
                || Objects.equals(req.getTargetStatus(), STATUS_APPROVED)) {
            upsertAgreement(application.getId(), req, now);
        }
    }

    private void upsertTrial(Long applicationId, OrgAdoptionStatusUpdateReq req, LocalDateTime now) {
        if (req.getTrialStartAt() == null || req.getTrialEndAt() == null) {
            throw invalidParamException("进入试养阶段需要填写试养开始和结束时间");
        }
        AdoptionTrialEntity trial = adoptionTrialService.lambdaQuery()
                .eq(AdoptionTrialEntity::getApplicationId, applicationId)
                .one();
        if (trial == null) {
            trial = new AdoptionTrialEntity();
            trial.setApplicationId(applicationId);
            trial.setCreatedAt(now);
        }
        trial.setStartAt(req.getTrialStartAt());
        trial.setEndAt(req.getTrialEndAt());
        trial.setStatus(0);
        trial.setEvaluation(req.getTrialEvaluation());
        trial.setUpdatedAt(now);
        adoptionTrialService.saveOrUpdate(trial);
    }

    private void upsertAgreement(Long applicationId, OrgAdoptionStatusUpdateReq req, LocalDateTime now) {
        if (!StringUtils.hasText(req.getAgreementFileUrl())) {
            return;
        }
        Integer signStatus = req.getAgreementSignStatus() == null ? 0 : req.getAgreementSignStatus();
        LocalDateTime signedAt = Objects.equals(signStatus, AGREEMENT_SIGNED) ? req.getSignedAt() : null;
        AdoptionAgreementEntity agreement = adoptionAgreementService.lambdaQuery()
                .eq(AdoptionAgreementEntity::getApplicationId, applicationId)
                .orderByDesc(AdoptionAgreementEntity::getCreatedAt)
                .last("LIMIT 1")
                .one();
        if (agreement == null) {
            agreement = new AdoptionAgreementEntity();
            agreement.setApplicationId(applicationId);
            agreement.setCreatedAt(now);
            agreement.setAgreementType(req.getAgreementType() == null ? 1 : req.getAgreementType());
            agreement.setFileUrl(req.getAgreementFileUrl().trim());
            agreement.setSignStatus(signStatus);
            agreement.setSignedAt(signedAt);
            agreement.setUpdatedAt(now);
            adoptionAgreementService.save(agreement);
            return;
        }

        adoptionAgreementService.lambdaUpdate()
                .eq(AdoptionAgreementEntity::getId, agreement.getId())
                .set(AdoptionAgreementEntity::getAgreementType, req.getAgreementType() == null ? 1 : req.getAgreementType())
                .set(AdoptionAgreementEntity::getFileUrl, req.getAgreementFileUrl().trim())
                .set(AdoptionAgreementEntity::getSignStatus, signStatus)
                .set(AdoptionAgreementEntity::getSignedAt, signedAt)
                .set(!Objects.equals(signStatus, AGREEMENT_SIGNED), AdoptionAgreementEntity::getUserSignature, null)
                .set(!Objects.equals(signStatus, AGREEMENT_SIGNED), AdoptionAgreementEntity::getOrganizationSignature, null)
                .set(AdoptionAgreementEntity::getUpdatedAt, now)
                .update();
    }

    private void saveHistory(Long operatorId,
                             Long applicationId,
                             Integer fromStatus,
                             Integer targetStatus,
                             String operationNote,
                             LocalDateTime operationAt) {
        AdoptionHistoryEntity history = new AdoptionHistoryEntity();
        history.setApplicationId(applicationId);
        history.setFromStatus(fromStatus);
        history.setToStatus(targetStatus);
        history.setOperatorId(operatorId);
        history.setOperationNote(StringUtils.hasText(operationNote) ? operationNote.trim() : defaultOperationNote(targetStatus));
        history.setOperationAt(operationAt);
        adoptionHistoryService.save(history);
    }

    private String defaultOperationNote(Integer targetStatus) {
        return switch (targetStatus) {
            case STATUS_SCHEDULED -> "机构已预约领养沟通";
            case STATUS_INTERVIEW -> "机构确认进入面谈";
            case STATUS_TRIAL -> "机构安排试养";
            case STATUS_PENDING_CONFIRM -> "试养完成，等待最终确认";
            case STATUS_APPROVED -> "机构确认领养通过";
            case STATUS_REJECTED -> "机构拒绝领养申请";
            case STATUS_CANCELLED -> "机构取消领养申请";
            default -> "机构更新领养状态";
        };
    }

    // ==================== 共享私有方法 ====================

    private void syncAnimalStatus(AdoptionApplicationEntity application, Integer targetStatus) {
        Integer animalStatus = switch (targetStatus) {
            case STATUS_SCHEDULED, STATUS_INTERVIEW -> ANIMAL_STATUS_RESERVED;
            case STATUS_TRIAL, STATUS_PENDING_CONFIRM -> ANIMAL_STATUS_TRIAL;
            case STATUS_APPROVED -> ANIMAL_STATUS_ADOPTED;
            case STATUS_REJECTED, STATUS_CANCELLED -> canReleaseAnimal(application)
                    ? ANIMAL_STATUS_ADOPTABLE : null;
            default -> null;
        };
        if (animalStatus == null) {
            return;
        }
        AnimalEntity animal = new AnimalEntity();
        animal.setId(application.getAnimalId());
        animal.setStatus(animalStatus);
        animalService.updateById(animal);
    }

    private boolean canReleaseAnimal(AdoptionApplicationEntity application) {
        return lambdaQuery()
                .eq(AdoptionApplicationEntity::getAnimalId, application.getAnimalId())
                .ne(AdoptionApplicationEntity::getId, application.getId())
                .in(AdoptionApplicationEntity::getCurrentStatus,
                        STATUS_SCHEDULED,
                        STATUS_INTERVIEW,
                        STATUS_TRIAL,
                        STATUS_PENDING_CONFIRM)
                .count() == 0;
    }

    private AppAdoptionDetailResp toDetail(AdoptionApplicationEntity application) {
        List<AdoptionApplicationEntity> applications = List.of(application);
        List<Long> applicationIds = List.of(application.getId());
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(applications);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(applications);
        Map<Long, UserEntity> userMap = loadUserMap(applications);
        Map<Long, AdoptionTrialEntity> trialMap = loadTrialMap(applicationIds);
        Map<Long, AdoptionAgreementEntity> agreementMap = loadAgreementMap(applicationIds);
        Map<Long, Long> checkinCountMap = loadCheckinCountMap(applicationIds);
        List<AdoptionCheckinEntity> checkins = loadCheckins(application.getId());
        List<AdoptionHistoryEntity> histories = loadHistories(application.getId());
        return appAdoptionRecordConvert.toDetailResp(application, animalMap, coverMap, organizationMap,
                userMap, trialMap, agreementMap, checkinCountMap, checkins, histories);
    }

    private List<AppAdoptionRecordResp> toRecordList(List<AdoptionApplicationEntity> applications) {
        List<Long> applicationIds = applications.stream().map(AdoptionApplicationEntity::getId).toList();
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(applications);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(applications);
        Map<Long, UserEntity> userMap = loadUserMap(applications);
        Map<Long, AdoptionTrialEntity> trialMap = loadTrialMap(applicationIds);
        Map<Long, AdoptionAgreementEntity> agreementMap = loadAgreementMap(applicationIds);
        Map<Long, Long> checkinCountMap = loadCheckinCountMap(applicationIds);
        return applications.stream()
                .map(application -> appAdoptionRecordConvert.toRecordResp(application, animalMap, coverMap,
                        organizationMap, userMap, trialMap, agreementMap, checkinCountMap))
                .toList();
    }

    private AppAdoptionApplyResp toApplyResp(AdoptionApplicationEntity application, boolean duplicated) {
        AppAdoptionApplyResp resp = new AppAdoptionApplyResp();
        resp.setApplicationId(application.getId());
        resp.setAnimalId(application.getAnimalId());
        resp.setCurrentStatus(application.getCurrentStatus());
        resp.setCurrentStatusText(statusText(application.getCurrentStatus()));
        resp.setDuplicated(duplicated);
        return resp;
    }

    private AppAdoptionActiveResp toActiveResp(AdoptionApplicationEntity application) {
        AppAdoptionActiveResp resp = new AppAdoptionActiveResp();
        resp.setApplicationId(application.getId());
        resp.setAnimalId(application.getAnimalId());
        resp.setCurrentStatus(application.getCurrentStatus());
        resp.setCurrentStatusText(statusText(application.getCurrentStatus()));
        resp.setActive(true);
        return resp;
    }

    private AdoptionApplicationEntity loadOwnedApplicationForUpdate(Long userId, Long applicationId) {
        if (applicationId == null || applicationId <= 0) {
            throw invalidParamException("applicationId must be greater than 0");
        }
        AdoptionApplicationEntity application = lambdaQuery()
                .eq(AdoptionApplicationEntity::getId, applicationId)
                .eq(AdoptionApplicationEntity::getUserId, userId)
                .last("FOR UPDATE")
                .one();
        if (application == null) {
            throw invalidParamException("Adoption application not found");
        }
        return application;
    }

    private Map<Long, AnimalEntity> loadAnimalMap(List<AdoptionApplicationEntity> applications) {
        Set<Long> animalIds = applications.stream()
                .map(AdoptionApplicationEntity::getAnimalId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(animalIds)) {
            return Collections.emptyMap();
        }
        return animalService.lambdaQuery()
                .in(AnimalEntity::getId, animalIds)
                .list()
                .stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity()));
    }

    private Map<Long, OrganizationEntity> loadOrganizationMap(List<AdoptionApplicationEntity> applications) {
        Set<Long> organizationIds = applications.stream()
                .map(AdoptionApplicationEntity::getOrganizationId)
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

    private Map<Long, UserEntity> loadUserMap(List<AdoptionApplicationEntity> applications) {
        Set<Long> userIds = applications.stream()
                .map(AdoptionApplicationEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userService.lambdaQuery()
                .in(UserEntity::getId, userIds)
                .list()
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
    }

    private Map<Long, AnimalMediaEntity> loadCoverMap(Set<Long> animalIds) {
        if (CollectionUtils.isEmpty(animalIds)) {
            return Collections.emptyMap();
        }
        Map<Long, AnimalMediaEntity> coverMap = new LinkedHashMap<>();
        animalMediaService.lambdaQuery()
                .in(AnimalMediaEntity::getAnimalId, animalIds)
                .eq(AnimalMediaEntity::getMediaType, MEDIA_TYPE_IMAGE)
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .orderByDesc(AnimalMediaEntity::getUploadedAt)
                .list()
                .forEach(media -> coverMap.putIfAbsent(media.getAnimalId(), media));
        return coverMap;
    }

    private Map<Long, AdoptionTrialEntity> loadTrialMap(List<Long> applicationIds) {
        if (CollectionUtils.isEmpty(applicationIds)) {
            return Collections.emptyMap();
        }
        return adoptionTrialService.lambdaQuery()
                .in(AdoptionTrialEntity::getApplicationId, applicationIds)
                .list()
                .stream()
                .collect(Collectors.toMap(AdoptionTrialEntity::getApplicationId, Function.identity(),
                        (first, second) -> first));
    }

    private Map<Long, AdoptionAgreementEntity> loadAgreementMap(List<Long> applicationIds) {
        if (CollectionUtils.isEmpty(applicationIds)) {
            return Collections.emptyMap();
        }
        return adoptionAgreementService.lambdaQuery()
                .in(AdoptionAgreementEntity::getApplicationId, applicationIds)
                .orderByDesc(AdoptionAgreementEntity::getCreatedAt)
                .list()
                .stream()
                .collect(Collectors.toMap(AdoptionAgreementEntity::getApplicationId, Function.identity(),
                        (first, second) -> first));
    }

    private Map<Long, Long> loadCheckinCountMap(List<Long> applicationIds) {
        Map<Long, Long> countMap = applicationIds.stream()
                .collect(Collectors.toMap(Function.identity(), item -> 0L));
        adoptionCheckinMapper.countByApplicationIds(applicationIds)
                .forEach(row -> {
                    Number applicationId = (Number) row.get("applicationId");
                    Number checkinCount = (Number) row.get("checkinCount");
                    if (applicationId != null && checkinCount != null) {
                        countMap.put(applicationId.longValue(), checkinCount.longValue());
                    }
                });
        return countMap;
    }

    private List<AdoptionCheckinEntity> loadCheckins(Long applicationId) {
        return adoptionCheckinService.lambdaQuery()
                .eq(AdoptionCheckinEntity::getApplicationId, applicationId)
                .orderByDesc(AdoptionCheckinEntity::getCheckAt)
                .list();
    }

    private List<AdoptionHistoryEntity> loadHistories(Long applicationId) {
        return adoptionHistoryService.lambdaQuery()
                .eq(AdoptionHistoryEntity::getApplicationId, applicationId)
                .orderByAsc(AdoptionHistoryEntity::getOperationAt)
                .list();
    }

    private List<Integer> statusFilter(AppAdoptionRecordPageReq req) {
        if (!StringUtils.hasText(req.getTab())) {
            return Collections.emptyList();
        }
        return switch (req.getTab().trim().toLowerCase(Locale.ROOT)) {
            case "apply" -> List.of(0, 1, 2);
            case "trial" -> List.of(3);
            case "agreement" -> List.of(4, 5);
            case "checkin" -> List.of(5);
            default -> Collections.emptyList();
        };
    }

    // ==================== Org 类型转换 ====================

    private OrgAdoptionRecordResp toOrgRecord(AppAdoptionRecordResp src) {
        OrgAdoptionRecordResp dst = new OrgAdoptionRecordResp();
        dst.setApplicationId(src.getApplicationId());
        dst.setUserId(src.getUserId());
        dst.setApplicantName(src.getApplicantName());
        dst.setApplicantPhone(src.getApplicantPhone());
        dst.setAnimalId(src.getAnimalId());
        dst.setAnimalName(src.getAnimalName());
        dst.setAnimalCoverUrl(src.getAnimalCoverUrl());
        dst.setAnimalSize(src.getAnimalSize());
        dst.setAnimalGender(src.getAnimalGender());
        dst.setAnimalSterilized(src.getAnimalSterilized());
        dst.setOrganizationId(src.getOrganizationId());
        dst.setOrganizationName(src.getOrganizationName());
        dst.setMatchScore(src.getMatchScore());
        dst.setCurrentStatus(src.getCurrentStatus());
        dst.setCurrentStatusText(src.getCurrentStatusText());
        dst.setApplyNote(src.getApplyNote());
        dst.setApplyAt(src.getApplyAt());
        dst.setUpdatedAt(src.getUpdatedAt());
        dst.setTrialId(src.getTrialId());
        dst.setTrialStatus(src.getTrialStatus());
        dst.setTrialStartAt(src.getTrialStartAt());
        dst.setTrialEndAt(src.getTrialEndAt());
        dst.setAgreementId(src.getAgreementId());
        dst.setAgreementSignStatus(src.getAgreementSignStatus());
        dst.setSignedAt(src.getSignedAt());
        dst.setCheckinCount(src.getCheckinCount());
        return dst;
    }

    private OrgAdoptionDetailResp toOrgDetail(AppAdoptionDetailResp src) {
        OrgAdoptionDetailResp dst = new OrgAdoptionDetailResp();
        // 复制基础字段
        dst.setApplicationId(src.getApplicationId());
        dst.setUserId(src.getUserId());
        dst.setApplicantName(src.getApplicantName());
        dst.setApplicantPhone(src.getApplicantPhone());
        dst.setAnimalId(src.getAnimalId());
        dst.setAnimalName(src.getAnimalName());
        dst.setAnimalCoverUrl(src.getAnimalCoverUrl());
        dst.setAnimalSize(src.getAnimalSize());
        dst.setAnimalGender(src.getAnimalGender());
        dst.setAnimalSterilized(src.getAnimalSterilized());
        dst.setOrganizationId(src.getOrganizationId());
        dst.setOrganizationName(src.getOrganizationName());
        dst.setMatchScore(src.getMatchScore());
        dst.setCurrentStatus(src.getCurrentStatus());
        dst.setCurrentStatusText(src.getCurrentStatusText());
        dst.setApplyNote(src.getApplyNote());
        dst.setApplyAt(src.getApplyAt());
        dst.setUpdatedAt(src.getUpdatedAt());
        dst.setTrialId(src.getTrialId());
        dst.setTrialStatus(src.getTrialStatus());
        dst.setTrialStartAt(src.getTrialStartAt());
        dst.setTrialEndAt(src.getTrialEndAt());
        dst.setAgreementId(src.getAgreementId());
        dst.setAgreementSignStatus(src.getAgreementSignStatus());
        dst.setSignedAt(src.getSignedAt());
        dst.setCheckinCount(src.getCheckinCount());
        // 复制详情字段
        dst.setTrial(src.getTrial());
        dst.setAgreement(src.getAgreement());
        dst.setCheckinList(src.getCheckinList());
        dst.setHistoryList(src.getHistoryList());
        return dst;
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已预约";
            case 2 -> "面谈中";
            case 3 -> "试养中";
            case 4 -> "待确认";
            case 5 -> "已通过";
            case 6 -> "已拒绝";
            case 7 -> "已取消";
            default -> "未知";
        };
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private List<String> normalizeMediaUrls(String singleUrl, List<String> urls) {
        List<String> result = new java.util.ArrayList<>();
        if (StringUtils.hasText(singleUrl)) {
            result.add(singleUrl.trim());
        }
        if (urls != null) {
            urls.stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .filter(item -> !result.contains(item))
                    .forEach(result::add);
        }
        return result;
    }

    private String serializeMediaUrls(List<String> urls) {
        if (CollectionUtils.isEmpty(urls)) {
            return null;
        }
        if (urls.size() == 1) {
            return urls.get(0);
        }
        try {
            return objectMapper.writeValueAsString(urls);
        } catch (JsonProcessingException ex) {
            throw invalidParamException("媒体地址格式错误");
        }
    }
}
