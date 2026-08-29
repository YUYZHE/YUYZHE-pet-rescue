package com.yu.petrescue.organization.controller.platformadmin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationPageReq;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationStatusReq;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationUpdateReq;
import com.yu.petrescue.organization.dto.resp.PlatformOrganizationResp;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

import java.time.LocalDateTime;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 平台端机构管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/platform-admin/organizations")
public class PlatformOrganizationController {

    private final OrganizationService organizationService;

    /**
     * 分页查询机构。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<PlatformOrganizationResp>> page(@Valid @RequestBody PlatformOrganizationPageReq req) {
        Page<OrganizationEntity> page = organizationService.lambdaQuery()
                .eq(req.getStatus() != null, OrganizationEntity::getStatus, req.getStatus())
                .and(StringUtils.hasText(req.getKeyword()), wrapper -> wrapper
                        .like(OrganizationEntity::getName, req.getKeyword().trim())
                        .or()
                        .like(OrganizationEntity::getContactName, req.getKeyword().trim())
                        .or()
                        .like(OrganizationEntity::getContactPhone, req.getKeyword().trim())
                        .or()
                        .like(OrganizationEntity::getCity, req.getKeyword().trim()))
                .orderByDesc(OrganizationEntity::getCreatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<PlatformOrganizationResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toResp).toList());
        return ApiResponse.success(result);
    }

    /**
     * 查询机构详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<PlatformOrganizationResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        OrganizationEntity organization = organizationService.getById(id);
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        return ApiResponse.success(toResp(organization));
    }

    /**
     * 更新机构基础信息。
     */
    @PutMapping("/{id}")
    public ApiResponse<PlatformOrganizationResp> update(@PathVariable("id") @NotNull @Positive Long id,
                                                        @Valid @RequestBody PlatformOrganizationUpdateReq req) {
        OrganizationEntity organization = organizationService.getById(id);
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        organization.setName(req.getName().trim());
        organization.setType(trimToNull(req.getType()));
        organization.setLicenseCode(trimToNull(req.getLicenseCode()));
        organization.setContactName(trimToNull(req.getContactName()));
        organization.setContactPhone(trimToNull(req.getContactPhone()));
        organization.setContactEmail(trimToNull(req.getContactEmail()));
        organization.setProvince(trimToNull(req.getProvince()));
        organization.setCity(trimToNull(req.getCity()));
        organization.setAddress(trimToNull(req.getAddress()));
        organization.setLatitude(req.getLatitude());
        organization.setLongitude(req.getLongitude());
        organization.setIntroduction(trimToNull(req.getIntroduction()));
        organization.setUpdatedAt(LocalDateTime.now());
        organizationService.updateById(organization);
        return detail(id);
    }

    /**
     * 更新机构状态。
     */
    @PutMapping("/{id}/status")
    public ApiResponse<PlatformOrganizationResp> updateStatus(@PathVariable("id") @NotNull @Positive Long id,
                                                              @Valid @RequestBody PlatformOrganizationStatusReq req) {
        OrganizationEntity organization = organizationService.getById(id);
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        organization.setStatus(req.getStatus());
        organization.setUpdatedAt(LocalDateTime.now());
        organizationService.updateById(organization);
        return detail(id);
    }

    private PlatformOrganizationResp toResp(OrganizationEntity organization) {
        PlatformOrganizationResp resp = new PlatformOrganizationResp();
        resp.setId(organization.getId());
        resp.setName(organization.getName());
        resp.setType(organization.getType());
        resp.setLicenseCode(organization.getLicenseCode());
        resp.setContactName(organization.getContactName());
        resp.setContactPhone(organization.getContactPhone());
        resp.setContactEmail(organization.getContactEmail());
        resp.setProvince(organization.getProvince());
        resp.setCity(organization.getCity());
        resp.setAddress(organization.getAddress());
        resp.setLatitude(organization.getLatitude());
        resp.setLongitude(organization.getLongitude());
        resp.setIntroduction(organization.getIntroduction());
        resp.setStatus(organization.getStatus());
        resp.setStatusText(statusText(organization.getStatus()));
        resp.setCreatedAt(organization.getCreatedAt());
        resp.setUpdatedAt(organization.getUpdatedAt());
        return resp;
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "启用";
            case 2 -> "禁用";
            default -> "未知";
        };
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
