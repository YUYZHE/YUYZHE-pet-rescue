package com.yu.petrescue.organization.service.impl;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_APPLICATION_NOT_FOUND;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_APPLICATION_STATUS_INVALID;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_APPLICATION_TARGET_REQUIRED;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_APPLICATION_TYPE_INVALID;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.organization.dto.req.AppOrganizationApplicationCreateReq;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationApplicationReviewReq;
import com.yu.petrescue.organization.entity.OrganizationApplicationEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.mapper.OrganizationApplicationMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationApplicationService;
import com.yu.petrescue.organization.service.OrganizationService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 机构入驻申请服务实现。
 */
@Service
@RequiredArgsConstructor
public class OrganizationApplicationServiceImpl
        extends ServiceImpl<OrganizationApplicationMapper, OrganizationApplicationEntity>
        implements OrganizationApplicationService {

    private static final int ORGANIZATION_STATUS_ACTIVE = 1;

    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizationApplicationEntity create(Long applicantUserId, AppOrganizationApplicationCreateReq req) {
        String type = normalizeApplicationType(req.getApplicationType());
        if (TYPE_BIND_EXISTING.equals(type) && req.getTargetOrganizationId() == null) {
            throw exception(ORGANIZATION_APPLICATION_TARGET_REQUIRED);
        }

        OrganizationApplicationEntity application = new OrganizationApplicationEntity();
        application.setApplicantUserId(applicantUserId);
        application.setApplicationType(type);
        application.setTargetOrganizationId(req.getTargetOrganizationId());
        application.setOrganizationName(trimToNull(req.getOrganizationName()));
        application.setOrganizationType(trimToNull(req.getOrganizationType()));
        application.setLicenseCode(trimToNull(req.getLicenseCode()));
        application.setContactName(trimToNull(req.getContactName()));
        application.setContactPhone(trimToNull(req.getContactPhone()));
        application.setContactEmail(trimToNull(req.getContactEmail()));
        application.setProvince(trimToNull(req.getProvince()));
        application.setCity(trimToNull(req.getCity()));
        application.setAddress(trimToNull(req.getAddress()));
        application.setLatitude(req.getLatitude());
        application.setLongitude(req.getLongitude());
        application.setIntroduction(trimToNull(req.getIntroduction()));
        application.setProofFiles(toJson(req.getProofFiles()));
        application.setReason(trimToNull(req.getReason()));
        application.setStatus(STATUS_PENDING);
        save(application);
        return application;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizationApplicationEntity review(Long reviewerUserId, Long applicationId,
                                                PlatformOrganizationApplicationReviewReq req) {
        OrganizationApplicationEntity application = getById(applicationId);
        if (application == null) {
            throw exception(ORGANIZATION_APPLICATION_NOT_FOUND);
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(application.getStatus())) {
            throw exception(ORGANIZATION_APPLICATION_STATUS_INVALID);
        }
        if (req.getStatus() != STATUS_APPROVED && req.getStatus() != STATUS_REJECTED) {
            throw exception(ORGANIZATION_APPLICATION_STATUS_INVALID);
        }

        application.setStatus(req.getStatus());
        application.setReviewRemark(trimToNull(req.getReviewRemark()));
        application.setReviewerUserId(reviewerUserId);
        application.setReviewedAt(LocalDateTime.now());

        if (req.getStatus() == STATUS_APPROVED) {
            Long organizationId = resolveApprovedOrganizationId(application, req.getTargetOrganizationId());
            application.setTargetOrganizationId(organizationId);
            String roleType = TYPE_NEW_ORG.equals(application.getApplicationType())
                    ? OrganizationAdminService.ROLE_OWNER
                    : OrganizationAdminService.ROLE_ADMIN;
            organizationAdminService.assignStaff(organizationId, application.getApplicantUserId(), roleType);
        }
        updateById(application);
        return application;
    }

    private Long resolveApprovedOrganizationId(OrganizationApplicationEntity application, Long reviewTargetOrganizationId) {
        String type = normalizeApplicationType(application.getApplicationType());
        if (TYPE_NEW_ORG.equals(type)) {
            OrganizationEntity organization = new OrganizationEntity();
            organization.setName(application.getOrganizationName());
            organization.setType(application.getOrganizationType());
            organization.setLicenseCode(application.getLicenseCode());
            organization.setContactName(application.getContactName());
            organization.setContactPhone(application.getContactPhone());
            organization.setContactEmail(application.getContactEmail());
            organization.setProvince(application.getProvince());
            organization.setCity(application.getCity());
            organization.setAddress(application.getAddress());
            organization.setLatitude(application.getLatitude());
            organization.setLongitude(application.getLongitude());
            organization.setIntroduction(application.getIntroduction());
            organization.setStatus(ORGANIZATION_STATUS_ACTIVE);
            organizationService.save(organization);
            return organization.getId();
        }

        Long organizationId = reviewTargetOrganizationId != null
                ? reviewTargetOrganizationId
                : application.getTargetOrganizationId();
        if (organizationId == null) {
            throw exception(ORGANIZATION_APPLICATION_TARGET_REQUIRED);
        }
        OrganizationEntity organization = organizationService.getById(organizationId);
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        return organizationId;
    }

    private String normalizeApplicationType(String type) {
        String normalized = type == null ? "" : type.trim().toLowerCase();
        if (!TYPE_NEW_ORG.equals(normalized) && !TYPE_BIND_EXISTING.equals(normalized)) {
            throw exception(ORGANIZATION_APPLICATION_TYPE_INVALID);
        }
        return normalized;
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw exception(ORGANIZATION_APPLICATION_STATUS_INVALID);
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
