package com.yu.petrescue.volunteer.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerApplicationMapper;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.mapper.RoleMapper;
import com.yu.petrescue.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VolunteerApplicationServiceImplTest {

    private static final int APPROVED = 1;
    private static final int LEFT = 1;
    private static final int ACTIVE = 0;

    @Mock
    private VolunteerApplicationMapper applicationMapper;

    @Mock
    private VolunteerMapper volunteerMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    private VolunteerApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new VolunteerApplicationServiceImpl(volunteerMapper, roleMapper, userRoleMapper);
        ReflectionTestUtils.setField(service, "baseMapper", applicationMapper);
    }

    @Test
    void saveApprovedApplicationCreatesActiveVolunteerMembership() {
        VolunteerApplicationEntity application = approvedApplication();
        when(applicationMapper.insert(application)).thenReturn(1);
        mockVolunteerRoleNotAssigned();

        service.save(application);

        ArgumentCaptor<VolunteerEntity> captor = ArgumentCaptor.forClass(VolunteerEntity.class);
        verify(volunteerMapper).insert(captor.capture());
        VolunteerEntity volunteer = captor.getValue();
        assertThat(volunteer.getUserId()).isEqualTo(10L);
        assertThat(volunteer.getOrganizationId()).isEqualTo(20L);
        assertThat(volunteer.getRoleName()).isEqualTo("机构志愿者");
        assertThat(volunteer.getStatus()).isEqualTo(ACTIVE);
        assertThat(volunteer.getTotalHours()).isZero();
        assertThat(volunteer.getJoinedAt()).isNotNull();

        ArgumentCaptor<UserRoleEntity> userRoleCaptor = ArgumentCaptor.forClass(UserRoleEntity.class);
        verify(userRoleMapper).insert(userRoleCaptor.capture());
        assertThat(userRoleCaptor.getValue().getUserId()).isEqualTo(10L);
        assertThat(userRoleCaptor.getValue().getRoleId()).isEqualTo(7L);
        assertThat(userRoleCaptor.getValue().getAssignedAt()).isNotNull();
    }

    @Test
    void updateApprovedApplicationReactivatesExistingVolunteerMembership() {
        VolunteerApplicationEntity update = new VolunteerApplicationEntity();
        update.setId(1L);
        update.setStatus(APPROVED);

        VolunteerApplicationEntity latest = approvedApplication();
        VolunteerEntity existing = new VolunteerEntity();
        existing.setId(99L);
        existing.setStatus(LEFT);
        when(applicationMapper.updateById(update)).thenReturn(1);
        when(applicationMapper.selectById(1L)).thenReturn(latest);
        when(volunteerMapper.selectOne(any())).thenReturn(existing);
        mockVolunteerRoleNotAssigned();

        service.updateById(update);

        ArgumentCaptor<VolunteerEntity> captor = ArgumentCaptor.forClass(VolunteerEntity.class);
        verify(volunteerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ACTIVE);
        assertThat(captor.getValue().getJoinedAt()).isNotNull();
        verify(userRoleMapper).insert(any(UserRoleEntity.class));
    }

    private void mockVolunteerRoleNotAssigned() {
        RoleEntity role = new RoleEntity();
        role.setId(7L);
        role.setCode("volunteer");
        role.setName("志愿者");
        when(roleMapper.selectOne(any())).thenReturn(role);
        when(userRoleMapper.selectCount(any())).thenReturn(0L);
    }

    private VolunteerApplicationEntity approvedApplication() {
        VolunteerApplicationEntity application = new VolunteerApplicationEntity();
        application.setId(1L);
        application.setUserId(10L);
        application.setOrganizationId(20L);
        application.setStatus(APPROVED);
        return application;
    }
}
