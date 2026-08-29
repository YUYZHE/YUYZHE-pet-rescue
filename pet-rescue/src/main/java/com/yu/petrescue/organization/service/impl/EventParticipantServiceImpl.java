package com.yu.petrescue.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.organization.dto.req.AppEventParticipantPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantAuditReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantPageReq;
import com.yu.petrescue.organization.dto.resp.AppEventParticipantResp;
import com.yu.petrescue.organization.dto.resp.OrgEventParticipantResp;
import com.yu.petrescue.organization.entity.EventEntity;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants;
import com.yu.petrescue.organization.mapper.EventParticipantMapper;
import com.yu.petrescue.organization.service.EventParticipantService;
import com.yu.petrescue.organization.service.EventService;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.stream.Collectors;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 活动参与者关联服务实现类
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventParticipantServiceImpl extends ServiceImpl<EventParticipantMapper, EventParticipantEntity> implements EventParticipantService {

    private final EventService eventService;
    private final OrganizationAdminService organizationAdminService;
    private final UserMapper userMapper;
    private final VolunteerMapper volunteerMapper;

    private static final int STATUS_APPLIED = 0;
    private static final int STATUS_APPROVED = 1;
    private static final int STATUS_REJECTED = 2;
    private static final int STATUS_ATTENDED = 3;
    private static final int EVENT_TYPE_VOLUNTEER = 1;
    private static final int VOLUNTEER_STATUS_ACTIVE = 0;
    private static final String VOLUNTEER_ROLE_NAME = "volunteer";

    @Override
    public IPage<AppEventParticipantResp> pageCurrentUserEvents(Long userId, AppEventParticipantPageReq req) {
        IPage<EventParticipantEntity> page = this.lambdaQuery()
                .eq(EventParticipantEntity::getUserId, userId)
                .orderByDesc(EventParticipantEntity::getJoinedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<AppEventParticipantResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        Set<Long> eventIds = page.getRecords().stream()
                .map(EventParticipantEntity::getEventId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, EventEntity> eventMap = CollectionUtils.isEmpty(eventIds)
                ? Collections.emptyMap()
                : eventService.lambdaQuery()
                .in(EventEntity::getId, eventIds)
                .list()
                .stream()
                .collect(Collectors.toMap(EventEntity::getId, Function.identity()));

        result.setRecords(page.getRecords().stream()
                .map(participant -> toAppResp(participant, eventMap))
                .toList());
        return result;
    }

    @Override
    public IPage<OrgEventParticipantResp> orgPage(Long operatorId, Long eventId, OrgEventParticipantPageReq req) {
        EventEntity event = checkEventAccess(operatorId, eventId, req.getOrganizationId());
        LambdaQueryWrapper<EventParticipantEntity> wrapper = new LambdaQueryWrapper<EventParticipantEntity>()
                .eq(EventParticipantEntity::getEventId, eventId)
                .orderByDesc(EventParticipantEntity::getJoinedAt);
        if (req.getStatus() != null) {
            wrapper.eq(EventParticipantEntity::getStatus, req.getStatus());
        }

        IPage<EventParticipantEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        Page<OrgEventParticipantResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Map<Long, UserEntity> userMap = loadUserMap(page.getRecords());
        List<OrgEventParticipantResp> records = page.getRecords().stream()
                .map(item -> toOrgResp(item, event, userMap.get(item.getUserId())))
                .filter(item -> !StringUtils.hasText(req.getKeyword()) || matchesKeyword(item, req.getKeyword().trim()))
                .toList();
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgEventParticipantResp orgAudit(Long operatorId, Long eventId, Long participantId, OrgEventParticipantAuditReq req) {
        EventEntity event = checkEventAccess(operatorId, eventId, req.getOrganizationId());
        validateParticipantStatus(req.getStatus());
        EventParticipantEntity participant = getById(participantId);
        if (participant == null || !Objects.equals(participant.getEventId(), eventId)) {
            throw exception(OrganizationErrorCodeConstants.EVENT_PARTICIPANT_NOT_FOUND);
        }
        participant.setStatus(req.getStatus());
        if (StringUtils.hasText(req.getRemark())) {
            participant.setRemark(req.getRemark().trim());
        }
        updateById(participant);
        if (req.getStatus() == STATUS_ATTENDED) {
            syncVolunteerHoursIfNeeded(event, participant);
        }
        log.info("机构处理活动报名，operatorId={}，organizationId={}，eventId={}，participantId={}，status={}",
                operatorId, req.getOrganizationId(), eventId, participantId, req.getStatus());
        UserEntity user = userMapper.selectById(participant.getUserId());
        return toOrgResp(participant, event, user);
    }

    private AppEventParticipantResp toAppResp(EventParticipantEntity participant, Map<Long, EventEntity> eventMap) {
        EventEntity event = eventMap.get(participant.getEventId());
        AppEventParticipantResp resp = new AppEventParticipantResp();
        resp.setId(participant.getId());
        resp.setEventId(participant.getEventId());
        resp.setRoleName(participant.getRoleName());
        resp.setParticipantStatus(participant.getStatus());
        resp.setParticipantStatusText(participantStatusText(participant.getStatus()));
        resp.setJoinedAt(participant.getJoinedAt());
        if (event != null) {
            resp.setTitle(event.getTitle());
            resp.setLocation(event.getLocation());
            resp.setEventType(event.getEventType());
            resp.setEventTypeText(eventTypeText(event.getEventType()));
            resp.setEventStatus(event.getStatus());
            resp.setStartAt(event.getStartAt());
            resp.setEndAt(event.getEndAt());
        }
        return resp;
    }

    private String participantStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "未通过";
            case 3 -> "已参加";
            default -> "未知";
        };
    }

    private EventEntity checkEventAccess(Long operatorId, Long eventId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_FORBIDDEN);
        }
        EventEntity event = eventService.getById(eventId);
        if (event == null || !Objects.equals(event.getOrganizationId(), organizationId)) {
            throw exception(OrganizationErrorCodeConstants.EVENT_NOT_FOUND);
        }
        return event;
    }

    private void validateParticipantStatus(Integer status) {
        if (status == null || (status != STATUS_APPLIED && status != STATUS_APPROVED
                && status != STATUS_REJECTED && status != STATUS_ATTENDED)) {
            throw exception(OrganizationErrorCodeConstants.EVENT_PARTICIPANT_STATUS_INVALID);
        }
    }

    private Map<Long, UserEntity> loadUserMap(List<EventParticipantEntity> participants) {
        Set<Long> userIds = participants.stream()
                .map(EventParticipantEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(new LambdaQueryWrapper<UserEntity>().in(UserEntity::getId, userIds))
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity(), (left, right) -> left));
    }

    private OrgEventParticipantResp toOrgResp(EventParticipantEntity participant, EventEntity event, UserEntity user) {
        OrgEventParticipantResp resp = new OrgEventParticipantResp();
        resp.setId(participant.getId());
        resp.setEventId(participant.getEventId());
        resp.setEventTitle(event.getTitle());
        resp.setUserId(participant.getUserId());
        if (user != null) {
            resp.setUsername(StringUtils.hasText(user.getUsername()) ? user.getUsername() : "用户 #" + user.getId());
            resp.setPhone(user.getPhone());
        } else {
            resp.setUsername("用户 #" + participant.getUserId());
        }
        resp.setRoleName(participant.getRoleName());
        resp.setStatus(participant.getStatus());
        resp.setStatusText(participantStatusText(participant.getStatus()));
        resp.setJoinedAt(participant.getJoinedAt());
        resp.setRemark(participant.getRemark());
        return resp;
    }

    private boolean matchesKeyword(OrgEventParticipantResp item, String keyword) {
        return contains(item.getUsername(), keyword)
                || contains(item.getPhone(), keyword)
                || contains(item.getRoleName(), keyword)
                || contains(item.getRemark(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.contains(keyword);
    }

    /**
     * 志愿服务活动完成后，把实际参加记录沉淀到志愿者累计时长。
     * 这里只处理已是本机构志愿者的用户，避免活动报名绕过志愿者审核。
     */
    private void syncVolunteerHoursIfNeeded(EventEntity event, EventParticipantEntity participant) {
        if (!Objects.equals(event.getEventType(), EVENT_TYPE_VOLUNTEER)
                || !VOLUNTEER_ROLE_NAME.equals(participant.getRoleName())) {
            return;
        }
        int hours = calculateEventHours(event);
        if (hours <= 0) {
            return;
        }
        VolunteerEntity volunteer = volunteerMapper.selectOne(new LambdaQueryWrapper<VolunteerEntity>()
                .eq(VolunteerEntity::getUserId, participant.getUserId())
                .eq(VolunteerEntity::getOrganizationId, event.getOrganizationId())
                .eq(VolunteerEntity::getStatus, VOLUNTEER_STATUS_ACTIVE)
                .last("LIMIT 1"));
        if (volunteer == null) {
            log.info("活动参加者不是本机构服务中志愿者，不累加工时，eventId={}，participantId={}，userId={}",
                    event.getId(), participant.getId(), participant.getUserId());
            return;
        }
        volunteer.setTotalHours((volunteer.getTotalHours() == null ? 0 : volunteer.getTotalHours()) + hours);
        volunteerMapper.updateById(volunteer);
        log.info("活动完成后累加志愿者服务时长，eventId={}，participantId={}，volunteerId={}，hours={}",
                event.getId(), participant.getId(), volunteer.getId(), hours);
    }

    private int calculateEventHours(EventEntity event) {
        if (event.getStartAt() == null || event.getEndAt() == null || !event.getEndAt().isAfter(event.getStartAt())) {
            return 0;
        }
        long minutes = Duration.between(event.getStartAt(), event.getEndAt()).toMinutes();
        return Math.max(1, (int) Math.ceil(minutes / 60D));
    }

    private String eventTypeText(Integer eventType) {
        if (eventType == null) {
            return "普通公益";
        }
        return switch (eventType) {
            case 0 -> "普通公益";
            case 1 -> "志愿服务";
            case 2 -> "领养宣传";
            default -> "未知";
        };
    }
}
