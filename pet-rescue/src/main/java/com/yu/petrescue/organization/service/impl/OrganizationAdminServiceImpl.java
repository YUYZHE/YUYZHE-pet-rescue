package com.yu.petrescue.organization.service.impl;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_OWNER_REQUIRED;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_ACCOUNT_NOT_FOUND;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_NOT_FOUND;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_ROLE_INVALID;
import static com.yu.petrescue.user.constant.RoleConstants.ORG_ADMIN;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.mapper.OrganizationAdminMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.mapper.RoleMapper;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.user.mapper.UserRoleMapper;
import java.time.LocalDateTime;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 机构人员绑定服务实现。
 */
@Service
@RequiredArgsConstructor
public class OrganizationAdminServiceImpl
        extends ServiceImpl<OrganizationAdminMapper, OrganizationAdminEntity>
        implements OrganizationAdminService {

    private static final int STATUS_ACTIVE = 1;
    private static final int USER_STATUS_ACTIVE = 1;
    private static final Set<String> STAFF_MANAGER_ROLES = Set.of(ROLE_OWNER, ROLE_ADMIN);
    private static final Set<String> ALL_STAFF_ROLES = Set.of(ROLE_OWNER, ROLE_ADMIN, ROLE_STAFF);

    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final UserMapper userMapper;

    @Override
    public boolean canManage(Long userId, Long organizationId) {
        if (userId == null || organizationId == null) {
            return false;
        }
        Long count = baseMapper.selectCount(Wrappers.<OrganizationAdminEntity>lambdaQuery()
                .eq(OrganizationAdminEntity::getUserId, userId)
                .eq(OrganizationAdminEntity::getOrganizationId, organizationId)
                .eq(OrganizationAdminEntity::getStatus, STATUS_ACTIVE));
        return count != null && count > 0;
    }

    @Override
    public boolean canManageStaff(Long userId, Long organizationId) {
        if (userId == null || organizationId == null) {
            return false;
        }
        OrganizationAdminEntity assignment = baseMapper.selectOne(Wrappers.<OrganizationAdminEntity>lambdaQuery()
                .eq(OrganizationAdminEntity::getUserId, userId)
                .eq(OrganizationAdminEntity::getOrganizationId, organizationId)
                .eq(OrganizationAdminEntity::getStatus, STATUS_ACTIVE));
        return assignment != null && STAFF_MANAGER_ROLES.contains(normalizeRoleType(assignment.getRoleType()));
    }

    /**
     * 为机构绑定人员，并确保该用户具备进入机构端所需的全局 org_admin 角色。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizationAdminEntity assignStaff(Long organizationId, Long userId, String roleType) {
        String normalizedRole = normalizeRoleType(roleType);
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw exception(NOT_FOUND);
        }
        if (!Integer.valueOf(USER_STATUS_ACTIVE).equals(user.getStatus())) {
            throw exception(ORGANIZATION_STAFF_ACCOUNT_NOT_FOUND);
        }

        OrganizationAdminEntity existed = baseMapper.selectOne(Wrappers.<OrganizationAdminEntity>lambdaQuery()
                .eq(OrganizationAdminEntity::getOrganizationId, organizationId)
                .eq(OrganizationAdminEntity::getUserId, userId));
        if (existed == null) {
            existed = new OrganizationAdminEntity();
            existed.setOrganizationId(organizationId);
            existed.setUserId(userId);
            existed.setRoleType(normalizedRole);
            existed.setStatus(STATUS_ACTIVE);
            existed.setAssignedAt(LocalDateTime.now());
            baseMapper.insert(existed);
        } else {
            existed.setRoleType(normalizedRole);
            existed.setStatus(STATUS_ACTIVE);
            if (existed.getAssignedAt() == null) {
                existed.setAssignedAt(LocalDateTime.now());
            }
            baseMapper.updateById(existed);
        }
        ensureOrgAdminRole(userId);
        return existed;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizationAdminEntity updateStaff(Long staffId, String roleType, Integer status) {
        OrganizationAdminEntity staff = baseMapper.selectById(staffId);
        if (staff == null) {
            throw exception(ORGANIZATION_STAFF_NOT_FOUND);
        }
        String normalizedRole = normalizeRoleType(roleType);
        Integer normalizedStatus = status == null ? staff.getStatus() : status;
        if (normalizedStatus != 0 && normalizedStatus != STATUS_ACTIVE) {
            throw exception(ORGANIZATION_STAFF_ROLE_INVALID);
        }
        if (ROLE_OWNER.equals(normalizeRoleType(staff.getRoleType()))
                && (!ROLE_OWNER.equals(normalizedRole) || normalizedStatus != STATUS_ACTIVE)
                && countActiveOwners(staff.getOrganizationId()) <= 1) {
            throw exception(ORGANIZATION_OWNER_REQUIRED);
        }

        staff.setRoleType(normalizedRole);
        staff.setStatus(normalizedStatus);
        baseMapper.updateById(staff);
        return staff;
    }

    private String normalizeRoleType(String roleType) {
        String normalized = roleType == null ? "" : roleType.trim().toLowerCase();
        if (!ALL_STAFF_ROLES.contains(normalized)) {
            throw exception(ORGANIZATION_STAFF_ROLE_INVALID);
        }
        return normalized;
    }

    private long countActiveOwners(Long organizationId) {
        Long count = baseMapper.selectCount(Wrappers.<OrganizationAdminEntity>lambdaQuery()
                .eq(OrganizationAdminEntity::getOrganizationId, organizationId)
                .eq(OrganizationAdminEntity::getRoleType, ROLE_OWNER)
                .eq(OrganizationAdminEntity::getStatus, STATUS_ACTIVE));
        return count == null ? 0L : count;
    }

    private void ensureOrgAdminRole(Long userId) {
        RoleEntity role = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                .eq(RoleEntity::getCode, ORG_ADMIN));
        if (role == null) {
            throw exception(NOT_FOUND);
        }
        Long assigned = userRoleMapper.selectCount(Wrappers.<UserRoleEntity>lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId)
                .eq(UserRoleEntity::getRoleId, role.getId()));
        if (assigned != null && assigned > 0) {
            return;
        }
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(userId);
        userRole.setRoleId(role.getId());
        userRole.setAssignedAt(LocalDateTime.now());
        userRoleMapper.insert(userRole);
    }
}
