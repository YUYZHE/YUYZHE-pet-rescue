package com.yu.petrescue.organization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;

/**
 * Organization administrator assignment service.
 */
public interface OrganizationAdminService extends IService<OrganizationAdminEntity> {

    String ROLE_OWNER = "owner";
    String ROLE_ADMIN = "admin";
    String ROLE_STAFF = "staff";

    boolean canManage(Long userId, Long organizationId);

    boolean canManageStaff(Long userId, Long organizationId);

    OrganizationAdminEntity assignStaff(Long organizationId, Long userId, String roleType);

    OrganizationAdminEntity updateStaff(Long staffId, String roleType, Integer status);
}
