package com.yu.petrescue.organization.controller.platformadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationApplicationPageReq;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationApplicationReviewReq;
import com.yu.petrescue.organization.dto.resp.OrganizationApplicationResp;
import com.yu.petrescue.organization.entity.OrganizationApplicationEntity;
import com.yu.petrescue.organization.service.OrganizationApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 平台端机构入驻申请管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/platform-admin/organization-applications")
public class PlatformOrganizationApplicationController {

    private final OrganizationApplicationService organizationApplicationService;
    private final ObjectMapper objectMapper;

    /**
     * 分页查询机构入驻申请。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<OrganizationApplicationResp>> page(@Valid @RequestBody PlatformOrganizationApplicationPageReq req) {
        Page<OrganizationApplicationEntity> page = organizationApplicationService.lambdaQuery()
                .eq(req.getStatus() != null, OrganizationApplicationEntity::getStatus, req.getStatus())
                .and(StringUtils.hasText(req.getKeyword()), wrapper -> wrapper
                        .like(OrganizationApplicationEntity::getOrganizationName, req.getKeyword().trim())
                        .or()
                        .like(OrganizationApplicationEntity::getContactName, req.getKeyword().trim())
                        .or()
                        .like(OrganizationApplicationEntity::getContactPhone, req.getKeyword().trim()))
                .orderByDesc(OrganizationApplicationEntity::getCreatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));
        Page<OrganizationApplicationResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toResp).toList());
        return ApiResponse.success(result);
    }

    /**
     * 查询机构入驻申请详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<OrganizationApplicationResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        OrganizationApplicationEntity application = organizationApplicationService.getById(id);
        if (application == null) {
            throw exception(NOT_FOUND);
        }
        return ApiResponse.success(toResp(application));
    }

    /**
     * 审核机构入驻申请。
     */
    @PutMapping("/{id}/review")
    public ApiResponse<OrganizationApplicationResp> review(@PathVariable("id") @NotNull @Positive Long id,
                                                           @Valid @RequestBody PlatformOrganizationApplicationReviewReq req) {
        Long reviewerUserId = StpUtil.getLoginIdAsLong();
        OrganizationApplicationEntity application = organizationApplicationService.review(reviewerUserId, id, req);
        return ApiResponse.success(toResp(application));
    }

    private OrganizationApplicationResp toResp(OrganizationApplicationEntity application) {
        OrganizationApplicationResp resp = new OrganizationApplicationResp();
        resp.setId(application.getId());
        resp.setApplicantUserId(application.getApplicantUserId());
        resp.setApplicationType(application.getApplicationType());
        resp.setTargetOrganizationId(application.getTargetOrganizationId());
        resp.setOrganizationName(application.getOrganizationName());
        resp.setOrganizationType(application.getOrganizationType());
        resp.setLicenseCode(application.getLicenseCode());
        resp.setContactName(application.getContactName());
        resp.setContactPhone(application.getContactPhone());
        resp.setContactEmail(application.getContactEmail());
        resp.setProvince(application.getProvince());
        resp.setCity(application.getCity());
        resp.setAddress(application.getAddress());
        resp.setLatitude(application.getLatitude());
        resp.setLongitude(application.getLongitude());
        resp.setIntroduction(application.getIntroduction());
        resp.setProofFiles(parseProofFiles(application.getProofFiles()));
        resp.setReason(application.getReason());
        resp.setStatus(application.getStatus());
        resp.setStatusText(statusText(application.getStatus()));
        resp.setReviewRemark(application.getReviewRemark());
        resp.setReviewerUserId(application.getReviewerUserId());
        resp.setReviewedAt(application.getReviewedAt());
        resp.setCreatedAt(application.getCreatedAt());
        resp.setUpdatedAt(application.getUpdatedAt());
        return resp;
    }

    private List<String> parseProofFiles(String proofFiles) {
        if (!StringUtils.hasText(proofFiles)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(proofFiles, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "已拒绝";
            default -> "未知";
        };
    }
}
