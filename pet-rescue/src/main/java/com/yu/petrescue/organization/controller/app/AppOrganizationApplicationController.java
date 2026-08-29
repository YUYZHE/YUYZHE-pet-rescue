package com.yu.petrescue.organization.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.dto.PageQuery;
import com.yu.petrescue.organization.dto.req.AppOrganizationApplicationCreateReq;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 用户端机构入驻申请接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/organization-applications")
public class AppOrganizationApplicationController {

    private final OrganizationApplicationService organizationApplicationService;
    private final ObjectMapper objectMapper;

    /**
     * 提交机构入驻申请。审核通过后才会授予机构端权限。
     */
    @PostMapping
    public ApiResponse<OrganizationApplicationResp> create(@Valid @RequestBody AppOrganizationApplicationCreateReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        OrganizationApplicationEntity application = organizationApplicationService.create(userId, req);
        return ApiResponse.success(toResp(application));
    }

    /**
     * 查询我的机构入驻申请。
     */
    @GetMapping("/page")
    public ApiResponse<IPage<OrganizationApplicationResp>> page(@Valid PageQuery req) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<OrganizationApplicationEntity> page = organizationApplicationService.lambdaQuery()
                .eq(OrganizationApplicationEntity::getApplicantUserId, userId)
                .orderByDesc(OrganizationApplicationEntity::getCreatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));
        Page<OrganizationApplicationResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toResp).toList());
        return ApiResponse.success(result);
    }

    /**
     * 查询我的机构入驻申请详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<OrganizationApplicationResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        OrganizationApplicationEntity application = organizationApplicationService.lambdaQuery()
                .eq(OrganizationApplicationEntity::getId, id)
                .eq(OrganizationApplicationEntity::getApplicantUserId, userId)
                .one();
        if (application == null) {
            throw exception(NOT_FOUND);
        }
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
