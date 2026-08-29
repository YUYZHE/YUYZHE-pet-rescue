package com.yu.petrescue.adoption.convert;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionRecordResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionDetailResp;
import com.yu.petrescue.adoption.entity.AdoptionAgreementEntity;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;
import com.yu.petrescue.adoption.entity.AdoptionHistoryEntity;
import com.yu.petrescue.adoption.entity.AdoptionTrialEntity;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.user.entity.UserEntity;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Converts adoption workflow records into mobile-facing response DTOs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppAdoptionRecordConvert {

    private final MinioStorageService minioStorageService;
    private final ObjectMapper objectMapper;

    public AppAdoptionRecordResp toRecordResp(AdoptionApplicationEntity application,
                                              Map<Long, AnimalEntity> animalMap,
                                              Map<Long, AnimalMediaEntity> coverMap,
                                              Map<Long, OrganizationEntity> organizationMap,
                                              Map<Long, UserEntity> userMap,
                                              Map<Long, AdoptionTrialEntity> trialMap,
                                              Map<Long, AdoptionAgreementEntity> agreementMap,
                                              Map<Long, Long> checkinCountMap) {
        AnimalEntity animal = animalMap.get(application.getAnimalId());
        OrganizationEntity organization = organizationMap.get(application.getOrganizationId());
        UserEntity user = userMap.get(application.getUserId());
        AdoptionTrialEntity trial = trialMap.get(application.getId());
        AdoptionAgreementEntity agreement = agreementMap.get(application.getId());

        AppAdoptionRecordResp resp = new AppAdoptionRecordResp();
        resp.setApplicationId(application.getId());
        resp.setUserId(application.getUserId());
        if (user != null) {
            resp.setApplicantName(user.getUsername());
            resp.setApplicantPhone(user.getPhone());
        }
        resp.setAnimalId(application.getAnimalId());
        resp.setOrganizationId(application.getOrganizationId());
        resp.setOrganizationName(organization == null ? "救助机构" : organization.getName());
        resp.setMatchScore(application.getMatchScore());
        resp.setCurrentStatus(application.getCurrentStatus());
        resp.setCurrentStatusText(statusText(application.getCurrentStatus()));
        resp.setApplyNote(application.getApplyNote());
        resp.setApplyAt(application.getApplyAt());
        resp.setUpdatedAt(application.getUpdatedAt());
        resp.setCheckinCount(Math.toIntExact(checkinCountMap.getOrDefault(application.getId(), 0L)));

        if (animal != null) {
            resp.setAnimalName(animal.getName());
            resp.setAnimalSize(animal.getSize());
            resp.setAnimalGender(animal.getGender());
            resp.setAnimalSterilized(animal.getSterilized());
            resp.setAnimalCoverUrl(resolveMediaUrl(coverMap.get(animal.getId())));
        }
        if (trial != null) {
            resp.setTrialId(trial.getId());
            resp.setTrialStatus(trial.getStatus());
            resp.setTrialStartAt(trial.getStartAt());
            resp.setTrialEndAt(trial.getEndAt());
        }
        if (agreement != null) {
            resp.setAgreementId(agreement.getId());
            resp.setAgreementSignStatus(agreement.getSignStatus());
            resp.setSignedAt(agreement.getSignedAt());
        }
        return resp;
    }

    public AppAdoptionDetailResp toDetailResp(AdoptionApplicationEntity application,
                                              Map<Long, AnimalEntity> animalMap,
                                              Map<Long, AnimalMediaEntity> coverMap,
                                              Map<Long, OrganizationEntity> organizationMap,
                                              Map<Long, UserEntity> userMap,
                                              Map<Long, AdoptionTrialEntity> trialMap,
                                              Map<Long, AdoptionAgreementEntity> agreementMap,
                                              Map<Long, Long> checkinCountMap,
                                              java.util.List<AdoptionCheckinEntity> checkins,
                                              java.util.List<AdoptionHistoryEntity> histories) {
        AppAdoptionRecordResp record = toRecordResp(application, animalMap, coverMap, organizationMap,
                userMap, trialMap, agreementMap, checkinCountMap);
        AppAdoptionDetailResp resp = new AppAdoptionDetailResp();
        resp.setApplicationId(record.getApplicationId());
        resp.setUserId(record.getUserId());
        resp.setApplicantName(record.getApplicantName());
        resp.setApplicantPhone(record.getApplicantPhone());
        resp.setAnimalId(record.getAnimalId());
        resp.setAnimalName(record.getAnimalName());
        resp.setAnimalCoverUrl(record.getAnimalCoverUrl());
        resp.setAnimalSize(record.getAnimalSize());
        resp.setAnimalGender(record.getAnimalGender());
        resp.setAnimalSterilized(record.getAnimalSterilized());
        resp.setOrganizationId(record.getOrganizationId());
        resp.setOrganizationName(record.getOrganizationName());
        resp.setMatchScore(record.getMatchScore());
        resp.setCurrentStatus(record.getCurrentStatus());
        resp.setCurrentStatusText(record.getCurrentStatusText());
        resp.setApplyNote(record.getApplyNote());
        resp.setApplyAt(record.getApplyAt());
        resp.setUpdatedAt(record.getUpdatedAt());
        resp.setTrialId(record.getTrialId());
        resp.setTrialStatus(record.getTrialStatus());
        resp.setTrialStartAt(record.getTrialStartAt());
        resp.setTrialEndAt(record.getTrialEndAt());
        resp.setAgreementId(record.getAgreementId());
        resp.setAgreementSignStatus(record.getAgreementSignStatus());
        resp.setSignedAt(record.getSignedAt());
        resp.setCheckinCount(record.getCheckinCount());
        resp.setTrial(toTrialResp(trialMap.get(application.getId())));
        resp.setAgreement(toAgreementResp(agreementMap.get(application.getId())));
        resp.setCheckinList(checkins.stream().map(this::toCheckinResp).toList());
        resp.setHistoryList(histories.stream().map(this::toHistoryResp).toList());
        return resp;
    }

    private AppAdoptionDetailResp.Trial toTrialResp(AdoptionTrialEntity entity) {
        if (entity == null) {
            return null;
        }
        AppAdoptionDetailResp.Trial resp = new AppAdoptionDetailResp.Trial();
        resp.setId(entity.getId());
        resp.setStartAt(entity.getStartAt());
        resp.setEndAt(entity.getEndAt());
        resp.setStatus(entity.getStatus());
        resp.setStatusText(trialStatusText(entity.getStatus()));
        resp.setEvaluation(entity.getEvaluation());
        return resp;
    }

    private AppAdoptionDetailResp.Agreement toAgreementResp(AdoptionAgreementEntity entity) {
        if (entity == null) {
            return null;
        }
        AppAdoptionDetailResp.Agreement resp = new AppAdoptionDetailResp.Agreement();
        resp.setId(entity.getId());
        resp.setAgreementType(entity.getAgreementType());
        resp.setAgreementTypeText(agreementTypeText(entity.getAgreementType()));
        // 协议文件返回稳定 objectName，由前端通过 /file/preview 或 /file/download 访问。
        resp.setFileUrl(entity.getFileUrl());
        resp.setSignStatus(entity.getSignStatus());
        resp.setSignStatusText(signStatusText(entity.getSignStatus()));
        resp.setSignedAt(entity.getSignedAt());
        return resp;
    }

    private AppAdoptionDetailResp.Checkin toCheckinResp(AdoptionCheckinEntity entity) {
        AppAdoptionDetailResp.Checkin resp = new AppAdoptionDetailResp.Checkin();
        resp.setId(entity.getId());
        resp.setCheckAt(entity.getCheckAt());
        resp.setContentText(entity.getContentText());
        List<String> photoUrls = resolveObjectUrls(entity.getPhotoUrl());
        List<String> videoUrls = resolveObjectUrls(entity.getVideoUrl());
        resp.setPhotoUrls(photoUrls);
        resp.setVideoUrls(videoUrls);
        resp.setPhotoUrl(photoUrls.stream().findFirst().orElse(null));
        resp.setVideoUrl(videoUrls.stream().findFirst().orElse(null));
        resp.setRating(entity.getRating());
        resp.setRemark(entity.getRemark());
        return resp;
    }

    private AppAdoptionDetailResp.History toHistoryResp(AdoptionHistoryEntity entity) {
        AppAdoptionDetailResp.History resp = new AppAdoptionDetailResp.History();
        resp.setId(entity.getId());
        resp.setFromStatus(entity.getFromStatus());
        resp.setToStatus(entity.getToStatus());
        resp.setToStatusText(statusText(entity.getToStatus()));
        resp.setOperationNote(entity.getOperationNote());
        resp.setOperationAt(entity.getOperationAt());
        return resp;
    }

    private String resolveMediaUrl(AnimalMediaEntity media) {
        if (media == null || !StringUtils.hasText(media.getMediaUrl())) {
            return null;
        }
        return resolveObjectUrl(media.getMediaUrl());
    }

    private String resolveObjectUrl(String objectNameOrUrl) {
        if (!StringUtils.hasText(objectNameOrUrl)) {
            return null;
        }
        String value = objectNameOrUrl.trim();
        if (isHttpUrl(value)) {
            return value;
        }
        try {
            return minioStorageService.getPresignedUrl(value, 24);
        } catch (RuntimeException ex) {
            log.warn("File preview url generation failed, objectName={}", value);
            return null;
        }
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
            log.warn("Checkin media url parse failed, value={}", value);
            return Collections.emptyList();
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

    private String trialStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "进行中";
            case 1 -> "已完成";
            case 2 -> "已终止";
            default -> "未知";
        };
    }

    private String agreementTypeText(Integer type) {
        if (type == null) {
            return "协议";
        }
        return switch (type) {
            case 0 -> "试养协议";
            case 1 -> "正式领养协议";
            default -> "协议";
        };
    }

    private String signStatusText(Integer status) {
        if (status == null) {
            return "待签署";
        }
        return status == 1 ? "已签署" : "待签署";
    }

    private boolean isHttpUrl(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("http://") || normalized.startsWith("https://");
    }
}
