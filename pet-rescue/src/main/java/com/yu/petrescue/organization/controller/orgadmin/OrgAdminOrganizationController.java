package com.yu.petrescue.organization.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.OrgOrganizationUpdateReq;
import com.yu.petrescue.organization.dto.resp.OrgOrganizationProfileResp;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_FORBIDDEN;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_PERMISSION_DENIED;

/**
 * 机构端机构资料接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/organization/profile")
public class OrgAdminOrganizationController {

    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;

    /**
     * 查看当前机构资料。启用中的机构人员均可查看。
     */
    @GetMapping
    public ApiResponse<OrgOrganizationProfileResp> detail(@RequestParam("organizationId") @NotNull @Positive Long organizationId) {
        Long userId = StpUtil.getLoginIdAsLong();
        if (!organizationAdminService.canManage(userId, organizationId)) {
            throw exception(ORGANIZATION_FORBIDDEN);
        }
        OrganizationEntity organization = organizationService.getById(organizationId);
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        return ApiResponse.success(toResp(organization));
    }

    /**
     * 更新当前机构资料。只有创建人或管理员可以修改。
     */
    @PutMapping
    public ApiResponse<OrgOrganizationProfileResp> update(@RequestParam("organizationId") @NotNull @Positive Long organizationId,
                                                          @Valid @RequestBody OrgOrganizationUpdateReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        if (!organizationAdminService.canManageStaff(userId, organizationId)) {
            throw exception(ORGANIZATION_STAFF_PERMISSION_DENIED);
        }
        OrganizationEntity organization = organizationService.getById(organizationId);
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
        return ApiResponse.success(toResp(organization));
    }

    private OrgOrganizationProfileResp toResp(OrganizationEntity organization) {
        OrgOrganizationProfileResp resp = new OrgOrganizationProfileResp();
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
