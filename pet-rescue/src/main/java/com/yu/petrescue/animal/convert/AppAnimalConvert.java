package com.yu.petrescue.animal.convert;

import com.yu.petrescue.animal.dto.resp.AppAnimalDetailResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalListResp;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalHealthRecordEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Converts animal module entities into mobile-facing response DTOs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppAnimalConvert {

    private final MinioStorageService minioStorageService;

    public AppAnimalListResp toListResp(AnimalEntity animal, OrganizationEntity organization, AnimalMediaEntity cover) {
        return toListResp(animal, organization, cover, null);
    }

    public AppAnimalListResp toListResp(AnimalEntity animal,
                                        OrganizationEntity organization,
                                        AnimalMediaEntity cover,
                                        BigDecimal distanceKm) {
        AppAnimalListResp resp = new AppAnimalListResp();
        fillBaseAnimal(resp, animal, organization);
        resp.setDistanceKm(distanceKm);
        resp.setCoverUrl(resolveMediaUrl(cover));
        return resp;
    }

    public AppAnimalDetailResp toDetailResp(AnimalEntity animal,
                                            OrganizationEntity organization,
                                            List<AnimalMediaEntity> mediaList,
                                            AnimalHealthRecordEntity healthRecord) {
        AppAnimalDetailResp resp = new AppAnimalDetailResp();
        fillBaseAnimalDetail(resp, animal, organization);
        resp.setRescueDate(animal.getRescueDate());
        resp.setIntakeReason(animal.getIntakeReason());
        resp.setViewCount(animal.getViewCount());
        resp.setCoverUrl(mediaList.stream()
                .filter(item -> Objects.equals(item.getIsCover(), 1))
                .findFirst()
                .map(this::resolveMediaUrl)
                .orElseGet(() -> mediaList.stream().findFirst().map(this::resolveMediaUrl).orElse(null)));

        if (organization != null) {
            resp.setAddress(organization.getAddress());
            resp.setLatitude(organization.getLatitude());
            resp.setLongitude(organization.getLongitude());
            resp.setContactPhone(organization.getContactPhone());
            resp.setIntroduction(organization.getIntroduction());
        }
        resp.setMediaList(mediaList.stream().map(this::toMediaResp).toList());
        resp.setLatestHealthRecord(toHealthSummary(healthRecord));
        return resp;
    }

    private void fillBaseAnimal(AppAnimalListResp resp, AnimalEntity animal, OrganizationEntity organization) {
        resp.setId(animal.getId());
        resp.setName(animal.getName());
        resp.setSpecies(animal.getSpecies());
        resp.setBreed(animal.getBreed());
        resp.setGender(animal.getGender());
        resp.setBirthDate(animal.getBirthDate());
        resp.setAgeText(ageText(animal.getBirthDate()));
        resp.setColor(animal.getColor());
        resp.setWeightKg(animal.getWeightKg());
        resp.setSize(animal.getSize());
        resp.setHealthStatus(animal.getHealthStatus());
        resp.setSterilized(animal.getSterilized());
        resp.setVaccinationStatus(animal.getVaccinationStatus());
        resp.setStatus(animal.getStatus());
        resp.setStatusText(statusText(animal.getStatus()));
        resp.setOrganizationId(animal.getOrganizationId());
        resp.setOrganizationName(organization == null ? null : organization.getName());
        resp.setCity(organization == null ? null : organization.getCity());
        resp.setCreatedAt(animal.getCreatedAt());
    }

    private void fillBaseAnimalDetail(AppAnimalDetailResp resp, AnimalEntity animal, OrganizationEntity organization) {
        resp.setId(animal.getId());
        resp.setName(animal.getName());
        resp.setSpecies(animal.getSpecies());
        resp.setBreed(animal.getBreed());
        resp.setGender(animal.getGender());
        resp.setBirthDate(animal.getBirthDate());
        resp.setAgeText(ageText(animal.getBirthDate()));
        resp.setColor(animal.getColor());
        resp.setWeightKg(animal.getWeightKg());
        resp.setSize(animal.getSize());
        resp.setHealthStatus(animal.getHealthStatus());
        resp.setSterilized(animal.getSterilized());
        resp.setVaccinationStatus(animal.getVaccinationStatus());
        resp.setStatus(animal.getStatus());
        resp.setStatusText(statusText(animal.getStatus()));
        resp.setOrganizationId(animal.getOrganizationId());
        resp.setOrganizationName(organization == null ? null : organization.getName());
        resp.setCity(organization == null ? null : organization.getCity());
        resp.setCreatedAt(animal.getCreatedAt());
    }

    private AppAnimalDetailResp.Media toMediaResp(AnimalMediaEntity media) {
        AppAnimalDetailResp.Media resp = new AppAnimalDetailResp.Media();
        resp.setId(media.getId());
        resp.setMediaType(media.getMediaType());
        resp.setUrl(resolveMediaUrl(media));
        resp.setDescription(media.getDescription());
        resp.setIsCover(media.getIsCover());
        return resp;
    }

    private AppAnimalDetailResp.HealthSummary toHealthSummary(AnimalHealthRecordEntity entity) {
        if (entity == null) {
            return null;
        }
        AppAnimalDetailResp.HealthSummary resp = new AppAnimalDetailResp.HealthSummary();
        resp.setId(entity.getId());
        resp.setExaminationDate(entity.getExaminationDate());
        resp.setWeightKg(entity.getWeightKg());
        resp.setHealthDetails(entity.getHealthDetails());
        resp.setVaccinesAdministered(entity.getVaccinesAdministered());
        resp.setSurgeryDetails(entity.getSurgeryDetails());
        resp.setUpdatedAt(entity.getUpdatedAt());
        return resp;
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
            log.warn("Animal media url generation failed, mediaId={}, objectName={}", media.getId(), mediaUrl);
            return null;
        }
    }

    private boolean isHttpUrl(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("http://") || normalized.startsWith("https://");
    }

    private String ageText(LocalDate birthDate) {
        if (birthDate == null) {
            return "年龄未知";
        }
        Period period = Period.between(birthDate, LocalDate.now());
        if (period.getYears() > 0) {
            return period.getYears() + "岁";
        }
        if (period.getMonths() > 0) {
            return period.getMonths() + "个月";
        }
        return "未满1个月";
    }

    private String statusText(Integer status) {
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
}
