package com.yu.petrescue.adoption.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.adoption.dto.req.AppCommunityCheckinPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinRemarkReq;
import com.yu.petrescue.adoption.dto.resp.AppCommunityCheckinResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinSummaryResp;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;
import com.yu.petrescue.adoption.enums.AdoptionErrorCodeConstants;
import com.yu.petrescue.adoption.mapper.AdoptionApplicationMapper;
import com.yu.petrescue.adoption.mapper.AdoptionCheckinMapper;
import com.yu.petrescue.adoption.service.AdoptionCheckinService;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.mapper.AnimalMapper;
import com.yu.petrescue.animal.mapper.AnimalMediaMapper;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import java.time.LocalDateTime;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * AdoptionCheckin 服务实现。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdoptionCheckinServiceImpl extends ServiceImpl<AdoptionCheckinMapper, AdoptionCheckinEntity>
        implements AdoptionCheckinService {

    private static final String MEDIA_TYPE_IMAGE = "image";
    private static final int STATUS_TRIAL = 3;
    private static final int STATUS_APPROVED = 5;

    private final OrganizationAdminService organizationAdminService;
    private final AdoptionApplicationMapper adoptionApplicationMapper;
    private final AnimalMapper animalMapper;
    private final AnimalMediaMapper animalMediaMapper;
    private final UserMapper userMapper;
    private final MinioStorageService minioStorageService;
    private final ObjectMapper objectMapper;

    @Override
    public IPage<AppCommunityCheckinResp> appCommunityPage(AppCommunityCheckinPageReq req) {
        List<AdoptionApplicationEntity> applications = adoptionApplicationMapper.selectList(
                Wrappers.<AdoptionApplicationEntity>lambdaQuery()
                        .in(AdoptionApplicationEntity::getCurrentStatus, List.of(STATUS_TRIAL, STATUS_APPROVED)));
        if (CollectionUtils.isEmpty(applications)) {
            return Page.of(req.getPageNo(), req.getPageSize(), 0);
        }

        List<Long> applicationIds = applications.stream().map(AdoptionApplicationEntity::getId).toList();
        IPage<AdoptionCheckinEntity> checkinPage = this.page(Page.of(req.getPageNo(), req.getPageSize()),
                Wrappers.<AdoptionCheckinEntity>lambdaQuery()
                        .in(AdoptionCheckinEntity::getApplicationId, applicationIds)
                        .orderByDesc(AdoptionCheckinEntity::getCheckAt)
                        .orderByDesc(AdoptionCheckinEntity::getId));
        Page<AppCommunityCheckinResp> result = Page.of(checkinPage.getCurrent(), checkinPage.getSize(), checkinPage.getTotal());
        if (CollectionUtils.isEmpty(checkinPage.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        Map<Long, AdoptionApplicationEntity> applicationMap = applications.stream()
                .collect(Collectors.toMap(AdoptionApplicationEntity::getId, Function.identity()));
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(applications);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, UserEntity> userMap = loadUserMap(applications);
        result.setRecords(checkinPage.getRecords().stream()
                .map(item -> toAppCommunityResp(item, applicationMap, animalMap, coverMap, userMap))
                .toList());
        return result;
    }

    @Override
    public AppCommunityCheckinResp appCommunityDetail(Long checkinId) {
        if (checkinId == null || checkinId <= 0) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        AdoptionCheckinEntity checkin = getById(checkinId);
        if (checkin == null) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        AdoptionApplicationEntity application = adoptionApplicationMapper.selectById(checkin.getApplicationId());
        if (application == null || (application.getCurrentStatus() != STATUS_TRIAL
                && application.getCurrentStatus() != STATUS_APPROVED)) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        Map<Long, AdoptionApplicationEntity> applicationMap = Map.of(application.getId(), application);
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(List.of(application));
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, UserEntity> userMap = loadUserMap(List.of(application));
        return toAppCommunityResp(checkin, applicationMap, animalMap, coverMap, userMap);
    }

    @Override
    public IPage<OrgAdoptionCheckinResp> orgPage(Long operatorId, OrgAdoptionCheckinPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());

        List<AdoptionApplicationEntity> applications = adoptionApplicationMapper.selectList(
                Wrappers.<AdoptionApplicationEntity>lambdaQuery()
                        .eq(AdoptionApplicationEntity::getOrganizationId, req.getOrganizationId())
                        .eq(req.getStatus() != null, AdoptionApplicationEntity::getCurrentStatus, req.getStatus()));
        if (CollectionUtils.isEmpty(applications)) {
            return Page.of(req.getPageNo(), req.getPageSize(), 0);
        }

        List<Long> applicationIds = applications.stream().map(AdoptionApplicationEntity::getId).toList();
        List<AdoptionCheckinEntity> checkins = this.lambdaQuery()
                .in(AdoptionCheckinEntity::getApplicationId, applicationIds)
                .orderByDesc(AdoptionCheckinEntity::getCheckAt)
                .list();
        if (CollectionUtils.isEmpty(checkins)) {
            return Page.of(req.getPageNo(), req.getPageSize(), 0);
        }

        Map<Long, AdoptionApplicationEntity> applicationMap = applications.stream()
                .collect(Collectors.toMap(AdoptionApplicationEntity::getId, Function.identity()));
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(applications);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, UserEntity> userMap = loadUserMap(applications);

        List<OrgAdoptionCheckinResp> records = checkins.stream()
                .map(item -> toResp(item, applicationMap, animalMap, coverMap, userMap))
                .filter(item -> matchesKeyword(item, req.getKeyword()))
                .toList();
        return toPage(records, req.getPageNo(), req.getPageSize());
    }

    @Override
    public IPage<OrgAdoptionCheckinSummaryResp> orgSummaryPage(Long operatorId, OrgAdoptionCheckinPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());

        List<AdoptionApplicationEntity> applications = adoptionApplicationMapper.selectList(
                Wrappers.<AdoptionApplicationEntity>lambdaQuery()
                        .eq(AdoptionApplicationEntity::getOrganizationId, req.getOrganizationId())
                        .eq(req.getStatus() != null, AdoptionApplicationEntity::getCurrentStatus, req.getStatus()));
        if (CollectionUtils.isEmpty(applications)) {
            return Page.of(req.getPageNo(), req.getPageSize(), 0);
        }

        List<Long> applicationIds = applications.stream().map(AdoptionApplicationEntity::getId).toList();
        List<AdoptionCheckinEntity> checkins = this.lambdaQuery()
                .in(AdoptionCheckinEntity::getApplicationId, applicationIds)
                .orderByDesc(AdoptionCheckinEntity::getCheckAt)
                .list();
        if (CollectionUtils.isEmpty(checkins)) {
            return Page.of(req.getPageNo(), req.getPageSize(), 0);
        }

        Map<Long, AdoptionApplicationEntity> applicationMap = applications.stream()
                .collect(Collectors.toMap(AdoptionApplicationEntity::getId, Function.identity()));
        Map<Long, List<AdoptionCheckinEntity>> checkinMap = checkins.stream()
                .collect(Collectors.groupingBy(AdoptionCheckinEntity::getApplicationId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(applications);
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, UserEntity> userMap = loadUserMap(applications);

        List<OrgAdoptionCheckinSummaryResp> records = checkinMap.entrySet().stream()
                .map(entry -> toSummaryResp(entry.getKey(), entry.getValue(), applicationMap, animalMap, coverMap, userMap))
                .filter(Objects::nonNull)
                .filter(item -> matchesKeyword(item, req.getKeyword()))
                .sorted((left, right) -> {
                    LocalDateTime leftTime = left.getLatestCheckAt();
                    LocalDateTime rightTime = right.getLatestCheckAt();
                    if (leftTime == null && rightTime == null) {
                        return 0;
                    }
                    if (leftTime == null) {
                        return 1;
                    }
                    if (rightTime == null) {
                        return -1;
                    }
                    return rightTime.compareTo(leftTime);
                })
                .toList();
        return toPage(records, req.getPageNo(), req.getPageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgAdoptionCheckinResp orgUpdateRemark(Long operatorId, Long checkinId, OrgAdoptionCheckinRemarkReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        AdoptionCheckinEntity checkin = getCheckinForOrganization(checkinId, req.getOrganizationId());
        checkin.setRemark(StringUtils.hasText(req.getRemark()) ? req.getRemark().trim() : null);
        checkin.setUpdatedAt(LocalDateTime.now());
        this.updateById(checkin);
        log.info("机构端更新回访备注完成，operatorId={}，organizationId={}，checkinId={}",
                operatorId, req.getOrganizationId(), checkinId);

        AdoptionApplicationEntity application = adoptionApplicationMapper.selectById(checkin.getApplicationId());
        Map<Long, AdoptionApplicationEntity> applicationMap = Map.of(application.getId(), application);
        Map<Long, AnimalEntity> animalMap = loadAnimalMap(List.of(application));
        Map<Long, AnimalMediaEntity> coverMap = loadCoverMap(animalMap.keySet());
        Map<Long, UserEntity> userMap = loadUserMap(List.of(application));
        return toResp(checkin, applicationMap, animalMap, coverMap, userMap);
    }

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_ORGANIZATION_FORBIDDEN);
        }
    }

    private AdoptionCheckinEntity getCheckinForOrganization(Long checkinId, Long organizationId) {
        if (checkinId == null || checkinId <= 0) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        AdoptionCheckinEntity checkin = this.getById(checkinId);
        if (checkin == null) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        AdoptionApplicationEntity application = adoptionApplicationMapper.selectById(checkin.getApplicationId());
        if (application == null || !Objects.equals(application.getOrganizationId(), organizationId)) {
            throw exception(AdoptionErrorCodeConstants.ADOPTION_CHECKIN_NOT_FOUND);
        }
        return checkin;
    }

    private Map<Long, AnimalEntity> loadAnimalMap(List<AdoptionApplicationEntity> applications) {
        Set<Long> animalIds = applications.stream()
                .map(AdoptionApplicationEntity::getAnimalId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(animalIds)) {
            return Collections.emptyMap();
        }
        return animalMapper.selectList(Wrappers.<AnimalEntity>lambdaQuery().in(AnimalEntity::getId, animalIds))
                .stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity()));
    }

    private Map<Long, AnimalMediaEntity> loadCoverMap(Set<Long> animalIds) {
        if (CollectionUtils.isEmpty(animalIds)) {
            return Collections.emptyMap();
        }
        Map<Long, AnimalMediaEntity> coverMap = new LinkedHashMap<>();
        animalMediaMapper.selectList(Wrappers.<AnimalMediaEntity>lambdaQuery()
                        .in(AnimalMediaEntity::getAnimalId, animalIds)
                        .eq(AnimalMediaEntity::getMediaType, MEDIA_TYPE_IMAGE)
                        .orderByDesc(AnimalMediaEntity::getIsCover)
                        .orderByDesc(AnimalMediaEntity::getUploadedAt))
                .forEach(media -> coverMap.putIfAbsent(media.getAnimalId(), media));
        return coverMap;
    }

    private Map<Long, UserEntity> loadUserMap(List<AdoptionApplicationEntity> applications) {
        Set<Long> userIds = applications.stream()
                .map(AdoptionApplicationEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(Wrappers.<UserEntity>lambdaQuery().in(UserEntity::getId, userIds))
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
    }

    private OrgAdoptionCheckinResp toResp(AdoptionCheckinEntity checkin,
                                          Map<Long, AdoptionApplicationEntity> applicationMap,
                                          Map<Long, AnimalEntity> animalMap,
                                          Map<Long, AnimalMediaEntity> coverMap,
                                          Map<Long, UserEntity> userMap) {
        AdoptionApplicationEntity application = applicationMap.get(checkin.getApplicationId());
        AnimalEntity animal = application == null ? null : animalMap.get(application.getAnimalId());
        UserEntity user = application == null ? null : userMap.get(application.getUserId());

        OrgAdoptionCheckinResp resp = new OrgAdoptionCheckinResp();
        resp.setId(checkin.getId());
        resp.setApplicationId(checkin.getApplicationId());
        resp.setOrganizationId(application == null ? null : application.getOrganizationId());
        resp.setUserId(application == null ? null : application.getUserId());
        resp.setApplicantName(user == null ? null : user.getUsername());
        resp.setApplicantPhone(user == null ? null : user.getPhone());
        resp.setAnimalId(application == null ? null : application.getAnimalId());
        resp.setAnimalName(animal == null ? null : animal.getName());
        resp.setAnimalCoverUrl(animal == null ? null : resolveMediaUrl(coverMap.get(animal.getId())));
        resp.setCurrentStatus(application == null ? null : application.getCurrentStatus());
        resp.setCurrentStatusText(statusText(resp.getCurrentStatus()));
        resp.setCheckAt(checkin.getCheckAt());
        resp.setContentText(checkin.getContentText());
        resp.setPhotoUrls(resolveObjectUrls(checkin.getPhotoUrl()));
        resp.setVideoUrls(resolveObjectUrls(checkin.getVideoUrl()));
        resp.setRating(checkin.getRating());
        resp.setRemark(checkin.getRemark());
        return resp;
    }

    private AppCommunityCheckinResp toAppCommunityResp(AdoptionCheckinEntity checkin,
                                                       Map<Long, AdoptionApplicationEntity> applicationMap,
                                                       Map<Long, AnimalEntity> animalMap,
                                                       Map<Long, AnimalMediaEntity> coverMap,
                                                       Map<Long, UserEntity> userMap) {
        AdoptionApplicationEntity application = applicationMap.get(checkin.getApplicationId());
        AnimalEntity animal = application == null ? null : animalMap.get(application.getAnimalId());
        UserEntity user = application == null ? null : userMap.get(application.getUserId());

        AppCommunityCheckinResp resp = new AppCommunityCheckinResp();
        resp.setId(checkin.getId());
        resp.setApplicationId(checkin.getApplicationId());
        resp.setUserId(application == null ? null : application.getUserId());
        resp.setUsername(user == null ? "爱心用户" : user.getUsername());
        resp.setAnimalId(application == null ? null : application.getAnimalId());
        resp.setAnimalName(animal == null ? null : animal.getName());
        resp.setAnimalCoverUrl(animal == null ? null : resolveMediaUrl(coverMap.get(animal.getId())));
        resp.setOrganizationId(application == null ? null : application.getOrganizationId());
        resp.setContentText(checkin.getContentText());
        resp.setPhotoUrls(resolveObjectUrls(checkin.getPhotoUrl()));
        resp.setVideoUrls(resolveObjectUrls(checkin.getVideoUrl()));
        resp.setRating(checkin.getRating());
        resp.setCheckAt(checkin.getCheckAt());
        return resp;
    }

    private OrgAdoptionCheckinSummaryResp toSummaryResp(Long applicationId,
                                                        List<AdoptionCheckinEntity> checkins,
                                                        Map<Long, AdoptionApplicationEntity> applicationMap,
                                                        Map<Long, AnimalEntity> animalMap,
                                                        Map<Long, AnimalMediaEntity> coverMap,
                                                        Map<Long, UserEntity> userMap) {
        AdoptionApplicationEntity application = applicationMap.get(applicationId);
        if (application == null || CollectionUtils.isEmpty(checkins)) {
            return null;
        }
        AdoptionCheckinEntity latest = checkins.get(0);
        AnimalEntity animal = animalMap.get(application.getAnimalId());
        UserEntity user = userMap.get(application.getUserId());

        OrgAdoptionCheckinSummaryResp resp = new OrgAdoptionCheckinSummaryResp();
        resp.setApplicationId(application.getId());
        resp.setOrganizationId(application.getOrganizationId());
        resp.setUserId(application.getUserId());
        resp.setApplicantName(user == null ? null : user.getUsername());
        resp.setApplicantPhone(user == null ? null : user.getPhone());
        resp.setAnimalId(application.getAnimalId());
        resp.setAnimalName(animal == null ? null : animal.getName());
        resp.setAnimalCoverUrl(animal == null ? null : resolveMediaUrl(coverMap.get(animal.getId())));
        resp.setCurrentStatus(application.getCurrentStatus());
        resp.setCurrentStatusText(statusText(application.getCurrentStatus()));
        resp.setCheckinCount(checkins.size());
        resp.setLatestCheckinId(latest.getId());
        resp.setLatestCheckAt(latest.getCheckAt());
        resp.setLatestContentText(latest.getContentText());
        resp.setLatestPhotoCount(mediaCount(latest.getPhotoUrl()));
        resp.setLatestVideoCount(mediaCount(latest.getVideoUrl()));
        resp.setLatestRating(latest.getRating());
        resp.setLatestRemark(latest.getRemark());
        return resp;
    }

    private boolean matchesKeyword(OrgAdoptionCheckinResp item, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String value = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(value, item.getApplicantName(), item.getApplicantPhone(),
                item.getAnimalName(), item.getContentText(), item.getRemark());
    }

    private boolean matchesKeyword(OrgAdoptionCheckinSummaryResp item, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String value = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(value, item.getApplicantName(), item.getApplicantPhone(),
                item.getAnimalName(), item.getLatestContentText(), item.getLatestRemark());
    }

    private Integer mediaCount(String storedValue) {
        return parseStoredMediaUrls(storedValue).size();
    }

    private boolean contains(String keyword, String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value) && value.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private <T> IPage<T> toPage(List<T> records, Long pageNo, Long pageSize) {
        long current = pageNo == null || pageNo <= 0 ? 1 : pageNo;
        long size = pageSize == null || pageSize <= 0 ? 10 : pageSize;
        long from = Math.min((current - 1) * size, records.size());
        long to = Math.min(from + size, records.size());
        Page<T> page = Page.of(current, size, records.size());
        page.setRecords(records.subList((int) from, (int) to));
        return page;
    }

    private String resolveMediaUrl(AnimalMediaEntity media) {
        if (media == null || !StringUtils.hasText(media.getMediaUrl())) {
            return null;
        }
        return resolveObjectUrl(media.getMediaUrl());
    }

    private List<String> resolveObjectUrls(String objectNamesOrUrls) {
        List<String> values = parseStoredMediaUrls(objectNamesOrUrls);
        if (values.isEmpty()) {
            return Collections.emptyList();
        }
        return values.stream()
                .map(this::resolveObjectUrl)
                .filter(StringUtils::hasText)
                .toList();
    }

    private List<String> parseStoredMediaUrls(String storedValue) {
        if (!StringUtils.hasText(storedValue)) {
            return Collections.emptyList();
        }
        String value = storedValue.trim();
        if (!value.startsWith("[")) {
            return List.of(value);
        }
        try {
            return objectMapper.readValue(value, new TypeReference<List<String>>() {
            }).stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .toList();
        } catch (JsonProcessingException ex) {
            log.warn("机构端回访媒体解析失败，value={}", value);
            return Collections.emptyList();
        }
    }

    private String resolveObjectUrl(String objectNameOrUrl) {
        if (!StringUtils.hasText(objectNameOrUrl)) {
            return null;
        }
        String value = objectNameOrUrl.trim();
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            return value;
        }
        try {
            return minioStorageService.getPresignedUrl(value, 24);
        } catch (RuntimeException ex) {
            log.warn("机构端回访媒体预览地址生成失败，objectName={}", value);
            return null;
        }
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
}
