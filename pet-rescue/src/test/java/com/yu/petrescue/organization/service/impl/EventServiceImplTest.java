package com.yu.petrescue.organization.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yu.petrescue.common.exception.ServiceException;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.dto.req.AppEventJoinReq;
import com.yu.petrescue.organization.entity.EventEntity;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants;
import com.yu.petrescue.organization.mapper.EventMapper;
import com.yu.petrescue.organization.mapper.EventParticipantMapper;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EventServiceImplTest {

    @Mock
    private OrganizationAdminService organizationAdminService;

    @Mock
    private EventMapper eventMapper;

    @Mock
    private EventParticipantMapper eventParticipantMapper;

    @Mock
    private OrganizationMapper organizationMapper;

    @Mock
    private MinioStorageService minioStorageService;

    @Mock
    private VolunteerMapper volunteerMapper;

    private EventServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EventServiceImpl(organizationAdminService, eventParticipantMapper, organizationMapper,
                minioStorageService, volunteerMapper);
        ReflectionTestUtils.setField(service, "baseMapper", eventMapper);
    }

    @Test
    void appJoinRejectsVolunteerEventWhenUserIsNotActiveVolunteerOfOrganization() {
        EventEntity event = new EventEntity();
        event.setId(10L);
        event.setOrganizationId(20L);
        event.setEventType(1);
        event.setStatus(0);
        event.setEndAt(LocalDateTime.now().plusDays(1));
        when(eventMapper.selectById(10L)).thenReturn(event);
        when(eventParticipantMapper.selectOne(any())).thenReturn(null);
        when(volunteerMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> service.appJoin(30L, 10L, new AppEventJoinReq()))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(OrganizationErrorCodeConstants.EVENT_VOLUNTEER_REQUIRED.code());
        verify(eventParticipantMapper, never()).insert(any(EventParticipantEntity.class));
    }
}
