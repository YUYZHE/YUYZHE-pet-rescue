package com.yu.petrescue.recommendation.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.recommendation.dto.req.AppFavoriteAnimalPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppFavoriteAnimalResp;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import com.yu.petrescue.recommendation.mapper.UserAnimalInteractionMapper;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * User behavior service. Favorite is stored as an explicit behavior so it can feed recommendation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserAnimalInteractionServiceImpl
        extends ServiceImpl<UserAnimalInteractionMapper, UserAnimalInteractionEntity>
        implements UserAnimalInteractionService {

    private static final int ANIMAL_STATUS_DRAFT = 0;
    private static final int ANIMAL_STATUS_OFFLINE = 5;
    private static final String MEDIA_TYPE_IMAGE = "image";
    private static final String USER_CENTER_CACHE_KEY =
            "T(com.yu.petrescue.user.constant.UserCacheKeyConstants).CENTER_INFO_PREFIX + T(cn.dev33.satoken.stp.StpUtil).getLoginIdAsLong()";

    private final AnimalService animalService;
    private final AnimalMediaService animalMediaService;
    private final OrganizationService organizationService;
    private final MinioStorageService minioStorageService;

    @Override
    public IPage<AppFavoriteAnimalResp> pageCurrentUserFavorites(AppFavoriteAnimalPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<UserAnimalInteractionEntity> mpPage = Page.of(req.getPageNo(), req.getPageSize());
        IPage<UserAnimalInteractionEntity> page = this.lambdaQuery()
                .eq(UserAnimalInteractionEntity::getUserId, userId)
                .eq(UserAnimalInteractionEntity::getActionType, ACTION_FAVORITE)
                .orderByDesc(UserAnimalInteractionEntity::getCreatedAt)
                .page(mpPage);

        Page<AppFavoriteAnimalResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        List<Long> animalIds = page.getRecords().stream()
                .map(UserAnimalInteractionEntity::getAnimalId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, AnimalEntity> animalMap = animalService.lambdaQuery()
                .in(AnimalEntity::getId, animalIds)
                .notIn(AnimalEntity::getStatus, ANIMAL_STATUS_DRAFT, ANIMAL_STATUS_OFFLINE)
                .list()
                .stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity()));

        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalIds);
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(animalMap.values());

        List<AppFavoriteAnimalResp> records = page.getRecords().stream()
                .map(interaction -> buildFavoriteResp(interaction, animalMap, coverMap, organizationMap))
                .filter(Objects::nonNull)
                .toList();
        result.setRecords(records);
        return result;
    }

    @CacheEvict(cacheNames = "user", key = USER_CENTER_CACHE_KEY)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean favorite(Long animalId) {
        Long userId = StpUtil.getLoginIdAsLong();
        AnimalEntity animal = getVisibleAnimal(animalId);
        boolean existed = exists(userId, animalId, ACTION_FAVORITE);
        if (existed) {
            log.debug("Animal favorite already exists, userId={}, animalId={}", userId, animalId);
            return true;
        }

        UserAnimalInteractionEntity entity = new UserAnimalInteractionEntity();
        entity.setUserId(userId);
        entity.setAnimalId(animal.getId());
        entity.setActionType(ACTION_FAVORITE);
        entity.setWeight(actionWeight(ACTION_FAVORITE));
        entity.setCreatedAt(LocalDateTime.now());
        saveIgnoringDuplicate(entity);
        log.info("User favorited animal, userId={}, animalId={}, interactionId={}", userId, animalId, entity.getId());
        return true;
    }

    @CacheEvict(cacheNames = "user", key = USER_CENTER_CACHE_KEY)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean unfavorite(Long animalId) {
        Long userId = StpUtil.getLoginIdAsLong();
        boolean removed = this.lambdaUpdate()
                .eq(UserAnimalInteractionEntity::getUserId, userId)
                .eq(UserAnimalInteractionEntity::getAnimalId, animalId)
                .eq(UserAnimalInteractionEntity::getActionType, ACTION_FAVORITE)
                .remove();
        log.info("User unfavorited animal, userId={}, animalId={}, removed={}", userId, animalId, removed);
        return true;
    }

    @Override
    public boolean isFavorited(Long animalId) {
        Long userId = StpUtil.getLoginIdAsLong();
        return exists(userId, animalId, ACTION_FAVORITE);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void recordAction(Long animalId, String actionType) {
        Long userId = StpUtil.getLoginIdAsLong();
        String normalizedAction = normalizeAction(actionType);
        getVisibleAnimal(animalId);

        boolean existed = exists(userId, animalId, normalizedAction);
        if (existed) {
            log.debug("Animal interaction already exists, userId={}, animalId={}, actionType={}",
                    userId, animalId, normalizedAction);
            return;
        }

        UserAnimalInteractionEntity entity = new UserAnimalInteractionEntity();
        entity.setUserId(userId);
        entity.setAnimalId(animalId);
        entity.setActionType(normalizedAction);
        entity.setWeight(actionWeight(normalizedAction));
        entity.setCreatedAt(LocalDateTime.now());
        saveIgnoringDuplicate(entity);
        log.info("Recorded animal interaction, userId={}, animalId={}, actionType={}",
                userId, animalId, normalizedAction);
    }

    @Override
    public long countFavorites(Long userId) {
        if (userId == null) {
            return 0;
        }
        return this.lambdaQuery()
                .eq(UserAnimalInteractionEntity::getUserId, userId)
                .eq(UserAnimalInteractionEntity::getActionType, ACTION_FAVORITE)
                .count();
    }

    private boolean exists(Long userId, Long animalId, String actionType) {
        return this.lambdaQuery()
                .eq(UserAnimalInteractionEntity::getUserId, userId)
                .eq(UserAnimalInteractionEntity::getAnimalId, animalId)
                .eq(UserAnimalInteractionEntity::getActionType, actionType)
                .count() > 0;
    }

    private AnimalEntity getVisibleAnimal(Long animalId) {
        if (animalId == null || animalId <= 0) {
            throw exception(BAD_REQUEST);
        }
        AnimalEntity animal = animalService.getById(animalId);
        if (animal == null
                || Objects.equals(animal.getStatus(), ANIMAL_STATUS_DRAFT)
                || Objects.equals(animal.getStatus(), ANIMAL_STATUS_OFFLINE)) {
            throw exception(NOT_FOUND);
        }
        return animal;
    }

    private Map<Long, AnimalMediaEntity> loadCoverMap(List<Long> animalIds) {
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

    private AppFavoriteAnimalResp buildFavoriteResp(UserAnimalInteractionEntity interaction,
                                                    Map<Long, AnimalEntity> animalMap,
                                                    Map<Long, AnimalMediaEntity> coverMap,
                                                    Map<Long, OrganizationEntity> organizationMap) {
        AnimalEntity animal = animalMap.get(interaction.getAnimalId());
        if (animal == null) {
            return null;
        }

        AppFavoriteAnimalResp resp = new AppFavoriteAnimalResp();
        resp.setId(interaction.getId());
        resp.setAnimalId(animal.getId());
        resp.setName(animal.getName());
        resp.setSpecies(animal.getSpecies());
        resp.setBreed(animal.getBreed());
        resp.setAge(ageText(animal.getBirthDate()));
        resp.setGender(animal.getGender());
        resp.setSize(animal.getSize());
        resp.setStatus(animal.getStatus());
        resp.setStatusText(animalStatusText(animal.getStatus()));

        OrganizationEntity organization = organizationMap.get(animal.getOrganizationId());
        if (organization != null) {
            resp.setOrganizationName(organization.getName());
            resp.setCity(organization.getCity());
        }
        resp.setActionAt(interaction.getCreatedAt());
        resp.setFavoritedAt(interaction.getCreatedAt());

        String coverUrl = resolveMediaUrl(coverMap.get(animal.getId()));
        resp.setCoverUrl(coverUrl);
        resp.setPhotoUrls(StringUtils.hasText(coverUrl) ? List.of(coverUrl) : Collections.emptyList());
        return resp;
    }

    private String ageText(LocalDate birthDate) {
        if (birthDate == null) {
            return null;
        }
        Period period = Period.between(birthDate, LocalDate.now());
        if (period.getYears() > 0) {
            return period.getYears() + "岁";
        }
        return Math.max(period.getMonths(), 1) + "个月";
    }

    private String animalStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "草稿";
            case 1 -> "可领养";
            case 2 -> "已预约";
            case 3 -> "试养中";
            case 4 -> "已领养";
            case 5 -> "已下架";
            default -> "未知";
        };
    }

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
            log.warn("Animal cover url generation failed, mediaId={}, objectName={}", media.getId(), mediaUrl);
            return null;
        }
    }

    private String normalizeAction(String actionType) {
        if (!StringUtils.hasText(actionType)) {
            throw exception(BAD_REQUEST);
        }
        String normalized = actionType.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case ACTION_VIEW, ACTION_FAVORITE, ACTION_APPLY, ACTION_SKIP, ACTION_SHARE -> normalized;
            default -> throw exception(BAD_REQUEST);
        };
    }

    private void saveIgnoringDuplicate(UserAnimalInteractionEntity entity) {
        try {
            this.save(entity);
        } catch (DuplicateKeyException ex) {
            log.debug("Animal interaction already exists after concurrent request, userId={}, animalId={}, actionType={}",
                    entity.getUserId(), entity.getAnimalId(), entity.getActionType());
        }
    }

    private BigDecimal actionWeight(String actionType) {
        return switch (actionType) {
            case ACTION_FAVORITE -> BigDecimal.valueOf(3);
            case ACTION_APPLY -> BigDecimal.valueOf(5);
            case ACTION_SHARE -> BigDecimal.valueOf(2);
            case ACTION_SKIP -> BigDecimal.valueOf(-1);
            default -> BigDecimal.ONE;
        };
    }

    private boolean isHttpUrl(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("http://") || normalized.startsWith("https://");
    }
}
