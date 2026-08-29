package com.yu.petrescue.organization.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yu.petrescue.common.exception.ServiceException;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants;
import com.yu.petrescue.organization.mapper.OrganizationAdminMapper;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.mapper.RoleMapper;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrganizationAdminServiceImplTest {

    @Mock
    private OrganizationAdminMapper organizationAdminMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private UserMapper userMapper;

    private OrganizationAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrganizationAdminServiceImpl(roleMapper, userRoleMapper, userMapper);
        ReflectionTestUtils.setField(service, "baseMapper", organizationAdminMapper);
    }

    @Test
    void assignStaffCreatesMembershipAndOrgAdminRole() {
        UserEntity user = new UserEntity();
        user.setId(10L);
        user.setStatus(1);
        when(userMapper.selectById(10L)).thenReturn(user);
        when(organizationAdminMapper.selectOne(any())).thenReturn(null);
        mockOrgAdminRoleNotAssigned();

        OrganizationAdminEntity result = service.assignStaff(20L, 10L, "staff");

        ArgumentCaptor<OrganizationAdminEntity> assignmentCaptor = ArgumentCaptor.forClass(OrganizationAdminEntity.class);
        verify(organizationAdminMapper).insert(assignmentCaptor.capture());
        assertThat(assignmentCaptor.getValue().getOrganizationId()).isEqualTo(20L);
        assertThat(assignmentCaptor.getValue().getUserId()).isEqualTo(10L);
        assertThat(assignmentCaptor.getValue().getRoleType()).isEqualTo("staff");
        assertThat(assignmentCaptor.getValue().getStatus()).isEqualTo(1);
        assertThat(result.getAssignedAt()).isNotNull();

        ArgumentCaptor<UserRoleEntity> userRoleCaptor = ArgumentCaptor.forClass(UserRoleEntity.class);
        verify(userRoleMapper).insert(userRoleCaptor.capture());
        assertThat(userRoleCaptor.getValue().getUserId()).isEqualTo(10L);
        assertThat(userRoleCaptor.getValue().getRoleId()).isEqualTo(7L);
        assertThat(userRoleCaptor.getValue().getAssignedAt()).isNotNull();
    }

    @Test
    void canManageStaffRequiresOwnerOrAdminRole() {
        OrganizationAdminEntity staff = new OrganizationAdminEntity();
        staff.setRoleType("staff");
        when(organizationAdminMapper.selectOne(any())).thenReturn(staff);

        assertThat(service.canManageStaff(10L, 20L)).isFalse();

        OrganizationAdminEntity admin = new OrganizationAdminEntity();
        admin.setRoleType("admin");
        when(organizationAdminMapper.selectOne(any())).thenReturn(admin);
        assertThat(service.canManageStaff(10L, 20L)).isTrue();
    }

    @Test
    void updateStaffRejectsRemovingLastOwner() {
        OrganizationAdminEntity owner = new OrganizationAdminEntity();
        owner.setId(1L);
        owner.setOrganizationId(20L);
        owner.setUserId(10L);
        owner.setRoleType("owner");
        owner.setStatus(1);
        when(organizationAdminMapper.selectById(1L)).thenReturn(owner);
        when(organizationAdminMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.updateStaff(1L, "admin", 1))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(OrganizationErrorCodeConstants.ORGANIZATION_OWNER_REQUIRED.code());

        verify(organizationAdminMapper, never()).updateById(any(OrganizationAdminEntity.class));
    }

    private void mockOrgAdminRoleNotAssigned() {
        RoleEntity role = new RoleEntity();
        role.setId(7L);
        role.setCode("org_admin");
        when(roleMapper.selectOne(any())).thenReturn(role);
        when(userRoleMapper.selectCount(any())).thenReturn(0L);
    }
}
