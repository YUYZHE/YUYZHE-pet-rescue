package com.yu.petrescue.organization.controller.app;

import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.resp.AppOrganizationDetailResp;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 用户端机构展示接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/organizations")
public class AppOrganizationController {

    private static final int ORGANIZATION_STATUS_ACTIVE = 1;
    private static final int ANIMAL_STATUS_ADOPTABLE = 1;

    private final OrganizationService organizationService;
    private final AnimalService animalService;

    /**
     * 查询机构详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<AppOrganizationDetailResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        OrganizationEntity organization = organizationService.lambdaQuery()
                .eq(OrganizationEntity::getId, id)
                .eq(OrganizationEntity::getStatus, ORGANIZATION_STATUS_ACTIVE)
                .one();
        if (organization == null) {
            throw exception(NOT_FOUND);
        }
        return ApiResponse.success(toResp(organization));
    }

    private AppOrganizationDetailResp toResp(OrganizationEntity organization) {
        AppOrganizationDetailResp resp = new AppOrganizationDetailResp();
        resp.setId(organization.getId());
        resp.setName(organization.getName());
        resp.setType(organization.getType());
        resp.setContactName(organization.getContactName());
        resp.setContactPhone(organization.getContactPhone());
        resp.setContactEmail(organization.getContactEmail());
        resp.setProvince(organization.getProvince());
        resp.setCity(organization.getCity());
        resp.setAddress(organization.getAddress());
        resp.setLatitude(organization.getLatitude());
        resp.setLongitude(organization.getLongitude());
        resp.setIntroduction(organization.getIntroduction());
        resp.setAdoptableAnimalCount(animalService.lambdaQuery()
                .eq(AnimalEntity::getOrganizationId, organization.getId())
                .eq(AnimalEntity::getStatus, ANIMAL_STATUS_ADOPTABLE)
                .count());
        return resp;
    }
}
