package com.yu.petrescue.animal.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import org.springframework.context.annotation.Lazy;
import com.yu.petrescue.animal.convert.AppAnimalConvert;
import com.yu.petrescue.animal.dto.req.AppAnimalPageReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalHealthRecordSaveReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalMediaCreateReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalPageReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalSaveReq;
import com.yu.petrescue.animal.dto.resp.*;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalHealthRecordEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.mapper.AnimalMapper;
import com.yu.petrescue.animal.service.AnimalHealthRecordService;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.common.util.GeoDistanceUtil;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppRecommendationExplanationResp;
import com.yu.petrescue.recommendation.service.RecommendationService;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.invalidParamException;

/**
 * Animal 统一服务实现。
 */
@Slf4j
@Service
public class AnimalServiceImpl extends ServiceImpl<AnimalMapper, AnimalEntity> implements AnimalService {

    private static final int STATUS_DRAFT = 0;
    private static final int ORG_ADMIN_ACTIVE = 1;
    private static final int ANIMAL_STATUS_ADOPTABLE = 1;
    private static final List<Integer> PUBLIC_VISIBLE_STATUSES = List.of(1, 2, 3, 4);
    private static final String SPECIES_CAT = "猫";
    private static final String SPECIES_DOG = "狗";
    private static final String SPECIES_OTHER = "其他";
    private static final String MEDIA_TYPE_IMAGE = "image";

    private final AnimalMediaService animalMediaService;
    private final AnimalHealthRecordService animalHealthRecordService;
    private final AdoptionApplicationService adoptionApplicationService;
    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;
    private final MinioStorageService minioStorageService;
    private final AppAnimalConvert appAnimalConvert;
    private final UserAnimalInteractionService userAnimalInteractionService;
    private final RecommendationService recommendationService;

    public AnimalServiceImpl(AnimalMediaService animalMediaService,
                             AnimalHealthRecordService animalHealthRecordService,
                             @Lazy AdoptionApplicationService adoptionApplicationService,
                             OrganizationService organizationService,
                             OrganizationAdminService organizationAdminService,
                             MinioStorageService minioStorageService,
                             AppAnimalConvert appAnimalConvert,
                             @Lazy UserAnimalInteractionService userAnimalInteractionService,
                             @Lazy RecommendationService recommendationService) {
        this.animalMediaService = animalMediaService;
        this.animalHealthRecordService = animalHealthRecordService;
        this.adoptionApplicationService = adoptionApplicationService;
        this.organizationService = organizationService;
        this.organizationAdminService = organizationAdminService;
        this.minioStorageService = minioStorageService;
        this.appAnimalConvert = appAnimalConvert;
        this.userAnimalInteractionService = userAnimalInteractionService;
        this.recommendationService = recommendationService;
    }

    // ==================== 用户端：分页列表 ====================

    @Override
    public IPage<AppAnimalListResp> appPage(AppAnimalPageReq req) {
        List<Long> cityOrganizationIds = loadOrganizationIdsByCity(req.getCity());
        if (StringUtils.hasText(req.getCity()) && cityOrganizationIds.isEmpty()) {
            return emptyPage(req);
        }

        if (hasCoordinate(req)) {
            return appPageByDistance(req, cityOrganizationIds);
        }

        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> wrapper = buildAppPageWrapper(req, cityOrganizationIds);
        wrapper.orderByDesc(AnimalEntity::getCreatedAt);

        IPage<AnimalEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        Page<AppAnimalListResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMapForAnimals(page.getRecords());
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMapForAnimals(page.getRecords().stream()
                .map(AnimalEntity::getId)
                .collect(Collectors.toSet()));
        result.setRecords(page.getRecords().stream()
                .map(animal -> appAnimalConvert.toListResp(
                        animal,
                        organizationMap.get(animal.getOrganizationId()),
                        coverMap.get(animal.getId())))
                .toList());
        return result;
    }

    @Override
    public AppAnimalDetailResp appDetail(Long id) {
        AnimalEntity animal = lambdaQuery()
                .eq(AnimalEntity::getId, id)
                .in(AnimalEntity::getStatus, PUBLIC_VISIBLE_STATUSES)
                .one();
        if (animal == null) {
            throw invalidParamException("Animal not found");
        }
        animal.setViewCount(animal.getViewCount() == null ? 1 : animal.getViewCount() + 1);
        updateById(animal);

        OrganizationEntity organization = organizationService.getById(animal.getOrganizationId());
        List<AnimalMediaEntity> mediaList = animalMediaService.lambdaQuery()
                .eq(AnimalMediaEntity::getAnimalId, animal.getId())
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .orderByDesc(AnimalMediaEntity::getUploadedAt)
                .list();
        AnimalHealthRecordEntity healthRecord = animalHealthRecordService.lambdaQuery()
                .eq(AnimalHealthRecordEntity::getAnimalId, animal.getId())
                .orderByDesc(AnimalHealthRecordEntity::getExaminationDate)
                .orderByDesc(AnimalHealthRecordEntity::getUpdatedAt)
                .last("LIMIT 1")
                .one();

        return appAnimalConvert.toDetailResp(animal, organization, mediaList, healthRecord);
    }

    @Override
    public AppAnimalDetailContextResp appDetailContext(Long id, AppRecommendationPageReq recommendationReq) {
        AppAnimalDetailResp animal = appDetail(id);

        AppAnimalDetailContextResp context = new AppAnimalDetailContextResp();
        context.setAnimal(animal);

        if (!StpUtil.isLogin()) {
            return context;
        }

        Long userId = StpUtil.getLoginIdAsLong();

        try {
            context.setFavorited(userAnimalInteractionService.isFavorited(id));
        } catch (RuntimeException ex) {
            log.warn("详情上下文获取收藏状态失败, animalId={}, userId={}", id, userId, ex);
        }

        try {
            com.yu.petrescue.adoption.dto.resp.AppAdoptionActiveResp activeApp = adoptionApplicationService.activeByAnimal(userId, id);
            if (activeApp != null && Boolean.TRUE.equals(activeApp.getActive())) {
                context.setActiveApplication(activeApp);
            }
        } catch (RuntimeException ex) {
            log.warn("详情上下文获取活跃申请失败, animalId={}, userId={}", id, userId, ex);
        }

        try {
            AppRecommendationExplanationResp explanation = recommendationService.getAnimalExplanation(id, recommendationReq);
            context.setRecommendationExplanation(explanation);
        } catch (RuntimeException ex) {
            log.warn("详情上下文获取推荐解释失败, animalId={}, userId={}", id, userId, ex);
        }

        return context;
    }

    private IPage<AppAnimalListResp> appPageByDistance(AppAnimalPageReq req, List<Long> organizationFilter) {
        List<OrganizationEntity> sortedOrganizations = loadDistanceSortedOrganizations(req, organizationFilter);
        if (CollectionUtils.isEmpty(sortedOrganizations)) {
            return emptyPage(req);
        }

        List<Long> sortedOrganizationIds = sortedOrganizations.stream()
                .map(OrganizationEntity::getId)
                .filter(Objects::nonNull)
                .toList();
        long total = count(buildAppPageWrapper(req, sortedOrganizationIds));
        Page<AppAnimalListResp> result = Page.of(req.getPageNo(), req.getPageSize(), total);
        if (total == 0) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        long offset = (req.getPageNo() - 1) * req.getPageSize();
        long remainSize = req.getPageSize();
        List<AnimalEntity> pageAnimals = new ArrayList<>();
        for (OrganizationEntity organization : sortedOrganizations) {
            if (organization.getId() == null || remainSize <= 0) {
                continue;
            }
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> orgWrapper = buildAppPageWrapper(req, List.of(organization.getId()));
            long orgTotal = count(orgWrapper);
            if (offset >= orgTotal) {
                offset -= orgTotal;
                continue;
            }

            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> pageWrapper = buildAppPageWrapper(req, List.of(organization.getId()));
            pageWrapper.orderByDesc(AnimalEntity::getCreatedAt)
                    .last("LIMIT " + offset + ", " + remainSize);
            List<AnimalEntity> orgAnimals = list(pageWrapper);
            pageAnimals.addAll(orgAnimals);
            remainSize -= orgAnimals.size();
            offset = 0;
        }

        Map<Long, OrganizationEntity> organizationMap = sortedOrganizations.stream()
                .filter(organization -> organization.getId() != null)
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity(), (left, right) -> left));
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMapForAnimals(pageAnimals.stream()
                .map(AnimalEntity::getId)
                .collect(Collectors.toSet()));
        result.setRecords(pageAnimals.stream()
                .map(animal -> {
                    OrganizationEntity organization = organizationMap.get(animal.getOrganizationId());
                    return appAnimalConvert.toListResp(animal, organization, coverMap.get(animal.getId()), appDistanceKm(req, organization));
                })
                .toList());
        return result;
    }

    private com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> buildAppPageWrapper(AppAnimalPageReq req, List<Long> cityOrganizationIds) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(AnimalEntity::getStatus, ANIMAL_STATUS_ADOPTABLE);
        if (StringUtils.hasText(req.getSpecies())) {
            String species = req.getSpecies().trim();
            if (SPECIES_OTHER.equals(species)) {
                wrapper.notIn(AnimalEntity::getSpecies, SPECIES_CAT, SPECIES_DOG);
            } else {
                wrapper.eq(AnimalEntity::getSpecies, species);
            }
        }
        wrapper.eq(StringUtils.hasText(req.getGender()), AnimalEntity::getGender, normalizeGender(req.getGender()));
        wrapper.eq(StringUtils.hasText(req.getSize()), AnimalEntity::getSize, normalizeText(req.getSize()));
        wrapper.eq(req.getSterilized() != null, AnimalEntity::getSterilized, req.getSterilized());
        wrapper.eq(StringUtils.hasText(req.getVaccinationStatus()), AnimalEntity::getVaccinationStatus, normalizeText(req.getVaccinationStatus()));
        applyAgeFilter(wrapper, req);
        wrapper.in(!cityOrganizationIds.isEmpty(), AnimalEntity::getOrganizationId, cityOrganizationIds);
        wrapper.and(StringUtils.hasText(req.getKeyword()), nested -> nested
                .like(AnimalEntity::getName, req.getKeyword())
                .or()
                .like(AnimalEntity::getBreed, req.getKeyword())
                .or()
                .like(AnimalEntity::getIntakeReason, req.getKeyword()));
        return wrapper;
    }

    private void applyAgeFilter(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnimalEntity> wrapper,
                                AppAnimalPageReq req) {
        LocalDate today = LocalDate.now();
        if (req.getAgeMinMonths() != null) {
            wrapper.le(AnimalEntity::getBirthDate, today.minusMonths(req.getAgeMinMonths()));
        }
        if (req.getAgeMaxMonths() != null) {
            wrapper.ge(AnimalEntity::getBirthDate, today.minusMonths(req.getAgeMaxMonths() + 1L).plusDays(1));
        }
    }

    private Page<AppAnimalListResp> emptyPage(AppAnimalPageReq req) {
        Page<AppAnimalListResp> page = Page.of(req.getPageNo(), req.getPageSize(), 0);
        page.setRecords(Collections.emptyList());
        return page;
    }

    private List<Long> loadOrganizationIdsByCity(String city) {
        if (!StringUtils.hasText(city)) {
            return Collections.emptyList();
        }
        return organizationService.lambdaQuery()
                .like(OrganizationEntity::getCity, city.trim())
                .eq(OrganizationEntity::getStatus, 1)
                .list()
                .stream()
                .map(OrganizationEntity::getId)
                .toList();
    }

    private List<OrganizationEntity> loadDistanceSortedOrganizations(AppAnimalPageReq req, List<Long> organizationFilter) {
        List<OrganizationEntity> orgs = organizationService.lambdaQuery()
                .eq(OrganizationEntity::getStatus, 1)
                .in(!CollectionUtils.isEmpty(organizationFilter), OrganizationEntity::getId, organizationFilter)
                .list();
        if (CollectionUtils.isEmpty(orgs)) {
            return Collections.emptyList();
        }
        return orgs.stream()
                .sorted(Comparator
                        .comparing((OrganizationEntity org) -> {
                            BigDecimal d = GeoDistanceUtil.distanceKm(
                                    req.getLatitude(), req.getLongitude(),
                                    org.getLatitude(), org.getLongitude());
                            return d == null;
                        })
                        .thenComparing(org -> {
                            BigDecimal d = GeoDistanceUtil.distanceKm(
                                    req.getLatitude(), req.getLongitude(),
                                    org.getLatitude(), org.getLongitude());
                            return d == null ? BigDecimal.ZERO : d;
                        })
                        .thenComparing(OrganizationEntity::getId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    private boolean hasCoordinate(AppAnimalPageReq req) {
        return GeoDistanceUtil.hasCoordinate(req.getLatitude(), req.getLongitude());
    }

    private BigDecimal appDistanceKm(AppAnimalPageReq req, OrganizationEntity organization) {
        if (organization == null) {
            return null;
        }
        return GeoDistanceUtil.distanceKm(req.getLatitude(), req.getLongitude(),
                organization.getLatitude(), organization.getLongitude());
    }

    private Map<Long, OrganizationEntity> loadOrganizationMapForAnimals(List<AnimalEntity> animals) {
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

    private Map<Long, AnimalMediaEntity> loadCoverMapForAnimals(Set<Long> animalIds) {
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

    private String normalizeGender(String gender) {
        return StringUtils.hasText(gender) ? gender.trim().toUpperCase() : gender;
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : value;
    }

    // ==================== 机构端：分页列表 ====================

    @Override
    public IPage<OrgAnimalResp> orgPage(Long operatorId, OrgAnimalPageReq req) {
        Long orgId = resolveOperatorOrgId(operatorId);

        Page<AnimalEntity> page = lambdaQuery()
                .eq(AnimalEntity::getOrganizationId, orgId)
                .eq(req.getStatus() != null, AnimalEntity::getStatus, req.getStatus())
                .eq(StringUtils.hasText(req.getSpecies()), AnimalEntity::getSpecies, req.getSpecies())
                .and(StringUtils.hasText(req.getKeyword()), w -> w
                        .like(AnimalEntity::getName, req.getKeyword())
                        .or()
                        .like(AnimalEntity::getBreed, req.getKeyword()))
                .orderByDesc(AnimalEntity::getUpdatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        List<AnimalEntity> animals = page.getRecords();
        if (animals.isEmpty()) {
            Page<OrgAnimalResp> empty = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
            empty.setRecords(List.of());
            return empty;
        }

        OrganizationEntity organization = organizationService.getById(orgId);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animals);

        List<OrgAnimalResp> respList = animals.stream()
                .map(animal -> {
                    AnimalMediaEntity cover = coverMap.get(animal.getId());
                    return toOrgResp(appAnimalConvert.toListResp(animal, organization, cover));
                })
                .toList();

        Page<OrgAnimalResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(respList);
        return result;
    }

    // ==================== 机构端：详情 ====================

    @Override
    public OrgAnimalDetailResp orgDetail(Long operatorId, Long id) {
        AnimalEntity animal = findAnimalOrThrow(id);
        assertCanManage(operatorId, animal.getOrganizationId());

        OrganizationEntity org = organizationService.getById(animal.getOrganizationId());
        AnimalMediaEntity cover = findCover(animal.getId());
        OrgAnimalResp base = toOrgResp(appAnimalConvert.toListResp(animal, org, cover));

        OrgAnimalDetailResp detail = new OrgAnimalDetailResp();
        // 拷贝基础字段
        detail.setId(base.getId());
        detail.setName(base.getName());
        detail.setSpecies(base.getSpecies());
        detail.setBreed(base.getBreed());
        detail.setGender(base.getGender());
        detail.setBirthDate(base.getBirthDate());
        detail.setAgeText(base.getAgeText());
        detail.setColor(base.getColor());
        detail.setWeightKg(base.getWeightKg());
        detail.setSize(base.getSize());
        detail.setHealthStatus(base.getHealthStatus());
        detail.setSterilized(base.getSterilized());
        detail.setVaccinationStatus(base.getVaccinationStatus());
        detail.setStatus(base.getStatus());
        detail.setStatusText(base.getStatusText());
        detail.setOrganizationId(base.getOrganizationId());
        detail.setOrganizationName(base.getOrganizationName());
        detail.setCoverUrl(base.getCoverUrl());
        detail.setCreatedAt(base.getCreatedAt());
        // 补充详情字段
        detail.setRescueDate(animal.getRescueDate());
        detail.setIntakeReason(animal.getIntakeReason());
        detail.setViewCount(animal.getViewCount());
        detail.setActivityLevel(animal.getActivityLevel());
        detail.setCareDifficulty(animal.getCareDifficulty());
        detail.setGoodWithChildren(animal.getGoodWithChildren());
        detail.setGoodWithElderly(animal.getGoodWithElderly());
        detail.setNeedCompanyLevel(animal.getNeedCompanyLevel());

        // 媒体列表（presigned URL + objectName）
        List<AnimalMediaEntity> mediaEntities = animalMediaService.lambdaQuery()
                .eq(AnimalMediaEntity::getAnimalId, id)
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .orderByDesc(AnimalMediaEntity::getUploadedAt)
                .list();
        detail.setMediaList(mediaEntities.stream().map(m -> {
            AnimalMediaResp r = new AnimalMediaResp();
            r.setId(m.getId());
            r.setAnimalId(m.getAnimalId());
            r.setObjectName(m.getMediaUrl());
            r.setMediaUrl(resolveMediaUrl(m));
            r.setMediaType(m.getMediaType());
            r.setDescription(m.getDescription());
            r.setIsCover(m.getIsCover());
            r.setUploadedBy(m.getUploadedBy());
            r.setUploadedAt(m.getUploadedAt());
            return r;
        }).toList());

        // 最新健康记录
        AnimalHealthRecordEntity healthRecord = animalHealthRecordService.lambdaQuery()
                .eq(AnimalHealthRecordEntity::getAnimalId, id)
                .orderByDesc(AnimalHealthRecordEntity::getExaminationDate)
                .last("LIMIT 1")
                .one();
        if (healthRecord != null) {
            AnimalHealthRecordResp hr = new AnimalHealthRecordResp();
            hr.setId(healthRecord.getId());
            hr.setAnimalId(healthRecord.getAnimalId());
            hr.setExaminationDate(healthRecord.getExaminationDate());
            hr.setVeterinarian(healthRecord.getVeterinarian());
            hr.setWeightKg(healthRecord.getWeightKg());
            hr.setHealthDetails(healthRecord.getHealthDetails());
            hr.setVaccinesAdministered(healthRecord.getVaccinesAdministered());
            hr.setSurgeryDetails(healthRecord.getSurgeryDetails());
            hr.setRemark(healthRecord.getRemark());
            hr.setCreatedAt(healthRecord.getCreatedAt());
            detail.setLatestHealthRecord(hr);
        }

        // 活跃领养申请数（排除已拒绝和已取消）
        long activeCount = adoptionApplicationService.lambdaQuery()
                .eq(AdoptionApplicationEntity::getAnimalId, id)
                .ne(AdoptionApplicationEntity::getCurrentStatus, 6)  // REJECTED
                .ne(AdoptionApplicationEntity::getCurrentStatus, 7)  // CANCELLED
                .count();
        detail.setActiveApplicationCount((int) activeCount);

        return detail;
    }

    // ==================== 机构端：新增 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgAnimalResp orgCreate(Long operatorId, OrgAnimalSaveReq req) {
        Long orgId = resolveOperatorOrgId(operatorId);

        AnimalEntity animal = new AnimalEntity();
        animal.setOrganizationId(orgId);
        fillEntity(animal, req);
        animal.setStatus(req.getStatus() != null ? req.getStatus() : STATUS_DRAFT);
        save(animal);

        if (StringUtils.hasText(req.getCoverObjectName())) {
            saveCoverMedia(animal.getId(), req.getCoverObjectName(), operatorId);
        }

        OrganizationEntity org = organizationService.getById(orgId);
        AnimalMediaEntity cover = findCover(animal.getId());
        return toOrgResp(appAnimalConvert.toListResp(animal, org, cover));
    }

    // ==================== 机构端：编辑 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgAnimalResp orgUpdate(Long operatorId, OrgAnimalSaveReq req) {
        if (req.getId() == null) {
            throw invalidParamException("编辑模式必须传 id");
        }
        AnimalEntity animal = findAnimalOrThrow(req.getId());
        assertCanManage(operatorId, animal.getOrganizationId());

        fillEntity(animal, req);
        if (req.getStatus() != null) {
            animal.setStatus(req.getStatus());
        }
        updateById(animal);

        if (StringUtils.hasText(req.getCoverObjectName())) {
            removeExistingCover(animal.getId());
            saveCoverMedia(animal.getId(), req.getCoverObjectName(), operatorId);
        }

        AnimalEntity refreshed = getById(animal.getId());
        OrganizationEntity org = organizationService.getById(refreshed.getOrganizationId());
        AnimalMediaEntity cover = findCover(refreshed.getId());
        return toOrgResp(appAnimalConvert.toListResp(refreshed, org, cover));
    }

    // ==================== 机构端：状态变更 ====================

    @Override
    public OrgAnimalResp orgUpdateStatus(Long operatorId, Long id, Integer status) {
        AnimalEntity animal = findAnimalOrThrow(id);
        assertCanManage(operatorId, animal.getOrganizationId());

        animal.setStatus(status);
        animal.setUpdatedAt(LocalDateTime.now());
        updateById(animal);

        OrganizationEntity org = organizationService.getById(animal.getOrganizationId());
        AnimalMediaEntity cover = findCover(animal.getId());
        return toOrgResp(appAnimalConvert.toListResp(animal, org, cover));
    }

    // ==================== 机构端：删除 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgDelete(Long operatorId, Long id) {
        AnimalEntity animal = findAnimalOrThrow(id);
        assertCanManage(operatorId, animal.getOrganizationId());
        removeById(id);
    }

    // ==================== 机构端：状态统计 ====================

    @Override
    public List<OrgAnimalStatusCountResp> orgStatusCount(Long operatorId) {
        Long orgId = resolveOperatorOrgId(operatorId);
        List<AnimalEntity> animals = lambdaQuery()
                .eq(AnimalEntity::getOrganizationId, orgId)
                .select(AnimalEntity::getStatus)
                .list();
        Map<Integer, Long> countMap = animals.stream()
                .collect(Collectors.groupingBy(AnimalEntity::getStatus, Collectors.counting()));
        return countMap.entrySet().stream()
                .map(e -> new OrgAnimalStatusCountResp(e.getKey(), e.getValue()))
                .sorted((a, b) -> Integer.compare(a.getStatus(), b.getStatus()))
                .toList();
    }

    // ==================== 机构端：关联媒体 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnimalMediaResp orgAddMedia(Long operatorId, Long animalId, OrgAnimalMediaCreateReq req) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        // 如果设为封面，先取消现有封面
        if (Integer.valueOf(1).equals(req.getIsCover())) {
            animalMediaService.lambdaUpdate()
                    .eq(AnimalMediaEntity::getAnimalId, animalId)
                    .eq(AnimalMediaEntity::getIsCover, 1)
                    .set(AnimalMediaEntity::getIsCover, 0)
                    .update();
        }

        AnimalMediaEntity entity = new AnimalMediaEntity();
        entity.setAnimalId(animalId);
        entity.setMediaUrl(req.getObjectName());
        entity.setMediaType(req.getMediaType());
        entity.setDescription(req.getDescription());
        entity.setIsCover(req.getIsCover() != null ? req.getIsCover() : 0);
        entity.setUploadedBy(operatorId);
        entity.setUploadedAt(LocalDateTime.now());
        animalMediaService.save(entity);

        // 返回带 presigned URL 的响应
        AnimalMediaResp r = new AnimalMediaResp();
        r.setId(entity.getId());
        r.setAnimalId(entity.getAnimalId());
        r.setObjectName(entity.getMediaUrl());
        r.setMediaUrl(resolveMediaUrl(entity));
        r.setMediaType(entity.getMediaType());
        r.setDescription(entity.getDescription());
        r.setIsCover(entity.getIsCover());
        r.setUploadedBy(entity.getUploadedBy());
        r.setUploadedAt(entity.getUploadedAt());
        return r;
    }

    // ==================== 机构端：删除媒体 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgDeleteMedia(Long operatorId, Long animalId, Long mediaId) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        AnimalMediaEntity media = animalMediaService.getById(mediaId);
        if (media == null || !media.getAnimalId().equals(animalId)) {
            throw exception(NOT_FOUND);
        }
        animalMediaService.removeById(mediaId);
    }

    // ==================== 机构端：设封面 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgSetMediaCover(Long operatorId, Long animalId, Long mediaId) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        AnimalMediaEntity media = animalMediaService.getById(mediaId);
        if (media == null || !media.getAnimalId().equals(animalId)) {
            throw exception(NOT_FOUND);
        }
        // 取消当前封面
        animalMediaService.lambdaUpdate()
                .eq(AnimalMediaEntity::getAnimalId, animalId)
                .eq(AnimalMediaEntity::getIsCover, 1)
                .set(AnimalMediaEntity::getIsCover, 0)
                .update();
        // 设置新封面
        media.setIsCover(1);
        animalMediaService.updateById(media);
    }

    // ==================== 机构端：健康记录列表 ====================

    @Override
    public List<AnimalHealthRecordResp> orgListHealthRecords(Long operatorId, Long animalId) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        return animalHealthRecordService.lambdaQuery()
                .eq(AnimalHealthRecordEntity::getAnimalId, animalId)
                .orderByDesc(AnimalHealthRecordEntity::getExaminationDate)
                .list()
                .stream()
                .map(this::toHealthRecordResp)
                .toList();
    }

    // ==================== 机构端：新增健康记录 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnimalHealthRecordResp orgAddHealthRecord(Long operatorId, Long animalId, OrgAnimalHealthRecordSaveReq req) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        AnimalHealthRecordEntity entity = new AnimalHealthRecordEntity();
        entity.setAnimalId(animalId);
        fillHealthRecord(entity, req);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        animalHealthRecordService.save(entity);

        // 同步更新动物表的健康状态和疫苗状态
        if (StringUtils.hasText(req.getHealthDetails())) {
            animal.setHealthStatus(req.getHealthDetails());
        }
        if (StringUtils.hasText(req.getVaccinesAdministered())) {
            animal.setVaccinationStatus(req.getVaccinesAdministered());
        }
        if (req.getWeightKg() != null) {
            animal.setWeightKg(req.getWeightKg());
        }
        updateById(animal);

        return toHealthRecordResp(entity);
    }

    // ==================== 机构端：编辑健康记录 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnimalHealthRecordResp orgUpdateHealthRecord(Long operatorId, Long animalId, Long recordId, OrgAnimalHealthRecordSaveReq req) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        AnimalHealthRecordEntity entity = animalHealthRecordService.getById(recordId);
        if (entity == null || !entity.getAnimalId().equals(animalId)) {
            throw exception(NOT_FOUND);
        }
        fillHealthRecord(entity, req);
        entity.setUpdatedAt(LocalDateTime.now());
        animalHealthRecordService.updateById(entity);

        return toHealthRecordResp(entity);
    }

    // ==================== 机构端：删除健康记录 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgDeleteHealthRecord(Long operatorId, Long animalId, Long recordId) {
        AnimalEntity animal = findAnimalOrThrow(animalId);
        assertCanManage(operatorId, animal.getOrganizationId());

        AnimalHealthRecordEntity entity = animalHealthRecordService.getById(recordId);
        if (entity == null || !entity.getAnimalId().equals(animalId)) {
            throw exception(NOT_FOUND);
        }
        animalHealthRecordService.removeById(recordId);
    }

    // ==================== 私有辅助 ====================

    private Long resolveOperatorOrgId(Long operatorId) {
        OrganizationAdminEntity assignment = organizationAdminService.lambdaQuery()
                .eq(OrganizationAdminEntity::getUserId, operatorId)
                .eq(OrganizationAdminEntity::getStatus, ORG_ADMIN_ACTIVE)
                .last("LIMIT 1")
                .one();
        if (assignment == null) {
            throw exception(FORBIDDEN);
        }
        return assignment.getOrganizationId();
    }

    private void assertCanManage(Long operatorId, Long orgId) {
        if (!organizationAdminService.canManage(operatorId, orgId)) {
            throw exception(FORBIDDEN);
        }
    }

    private AnimalEntity findAnimalOrThrow(Long id) {
        AnimalEntity animal = getById(id);
        if (animal == null) {
            throw exception(NOT_FOUND);
        }
        return animal;
    }

    private String resolveMediaUrl(AnimalMediaEntity media) {
        if (media == null || !StringUtils.hasText(media.getMediaUrl())) {
            return null;
        }
        String url = media.getMediaUrl();
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        try {
            return minioStorageService.getPresignedUrl(url, 24);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private void fillHealthRecord(AnimalHealthRecordEntity entity, OrgAnimalHealthRecordSaveReq req) {
        entity.setExaminationDate(req.getExaminationDate());
        entity.setVeterinarian(req.getVeterinarian());
        entity.setWeightKg(req.getWeightKg());
        entity.setHealthDetails(req.getHealthDetails());
        entity.setVaccinesAdministered(req.getVaccinesAdministered());
        entity.setSurgeryDetails(req.getSurgeryDetails());
        entity.setRemark(req.getRemark());
    }

    private AnimalHealthRecordResp toHealthRecordResp(AnimalHealthRecordEntity entity) {
        AnimalHealthRecordResp r = new AnimalHealthRecordResp();
        r.setId(entity.getId());
        r.setAnimalId(entity.getAnimalId());
        r.setExaminationDate(entity.getExaminationDate());
        r.setVeterinarian(entity.getVeterinarian());
        r.setWeightKg(entity.getWeightKg());
        r.setHealthDetails(entity.getHealthDetails());
        r.setVaccinesAdministered(entity.getVaccinesAdministered());
        r.setSurgeryDetails(entity.getSurgeryDetails());
        r.setRemark(entity.getRemark());
        r.setCreatedAt(entity.getCreatedAt());
        return r;
    }

    private void fillEntity(AnimalEntity animal, OrgAnimalSaveReq req) {
        animal.setName(req.getName());
        animal.setSpecies(req.getSpecies());
        animal.setBreed(req.getBreed());
        animal.setGender(req.getGender());
        animal.setSize(req.getSize());
        animal.setBirthDate(req.getBirthDate());
        animal.setColor(req.getColor());
        animal.setWeightKg(req.getWeightKg());
        animal.setRescueDate(req.getRescueDate());
        animal.setHealthStatus(req.getHealthStatus());
        animal.setSterilized(req.getSterilized());
        animal.setVaccinationStatus(req.getVaccinationStatus());
        animal.setIntakeReason(req.getIntakeReason());
        animal.setActivityLevel(req.getActivityLevel());
        animal.setCareDifficulty(req.getCareDifficulty());
        animal.setGoodWithChildren(req.getGoodWithChildren());
        animal.setGoodWithElderly(req.getGoodWithElderly());
        animal.setNeedCompanyLevel(req.getNeedCompanyLevel());
    }

    private Map<Long, AnimalMediaEntity> loadCoverMap(List<AnimalEntity> animals) {
        List<Long> animalIds = animals.stream().map(AnimalEntity::getId).toList();
        Map<Long, AnimalMediaEntity> coverMap = new java.util.LinkedHashMap<>();
        animalMediaService.lambdaQuery()
                .in(AnimalMediaEntity::getAnimalId, animalIds)
                .eq(AnimalMediaEntity::getMediaType, "image")
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .orderByDesc(AnimalMediaEntity::getUploadedAt)
                .list()
                .forEach(media -> coverMap.putIfAbsent(media.getAnimalId(), media));
        return coverMap;
    }

    private AnimalMediaEntity findCover(Long animalId) {
        return animalMediaService.lambdaQuery()
                .eq(AnimalMediaEntity::getAnimalId, animalId)
                .eq(AnimalMediaEntity::getMediaType, "image")
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .last("LIMIT 1")
                .one();
    }

    private void saveCoverMedia(Long animalId, String objectName, Long uploadedBy) {
        AnimalMediaEntity media = new AnimalMediaEntity();
        media.setAnimalId(animalId);
        media.setMediaUrl(objectName);
        media.setMediaType("image");
        media.setIsCover(1);
        media.setUploadedBy(uploadedBy);
        media.setUploadedAt(LocalDateTime.now());
        animalMediaService.save(media);
    }

    private void removeExistingCover(Long animalId) {
        animalMediaService.lambdaQuery()
                .eq(AnimalMediaEntity::getAnimalId, animalId)
                .eq(AnimalMediaEntity::getIsCover, 1)
                .list()
                .forEach(media -> animalMediaService.removeById(media.getId()));
    }

    private OrgAnimalResp toOrgResp(AppAnimalListResp src) {
        OrgAnimalResp dst = new OrgAnimalResp();
        dst.setId(src.getId());
        dst.setName(src.getName());
        dst.setSpecies(src.getSpecies());
        dst.setBreed(src.getBreed());
        dst.setGender(src.getGender());
        dst.setBirthDate(src.getBirthDate());
        dst.setAgeText(src.getAgeText());
        dst.setColor(src.getColor());
        dst.setWeightKg(src.getWeightKg());
        dst.setSize(src.getSize());
        dst.setHealthStatus(src.getHealthStatus());
        dst.setSterilized(src.getSterilized());
        dst.setVaccinationStatus(src.getVaccinationStatus());
        dst.setStatus(src.getStatus());
        dst.setStatusText(src.getStatusText());
        dst.setOrganizationId(src.getOrganizationId());
        dst.setOrganizationName(src.getOrganizationName());
        dst.setDistanceKm(src.getDistanceKm());
        dst.setCoverUrl(src.getCoverUrl());
        dst.setCreatedAt(src.getCreatedAt());
        return dst;
    }
}
