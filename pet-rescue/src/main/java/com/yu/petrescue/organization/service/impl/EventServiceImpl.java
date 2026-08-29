package com.yu.petrescue.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.organization.dto.req.AppEventJoinReq;
import com.yu.petrescue.organization.dto.req.AppEventPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventSaveReq;
import com.yu.petrescue.organization.dto.req.OrgEventStatusReq;
import com.yu.petrescue.organization.dto.resp.AppEventResp;
import com.yu.petrescue.organization.dto.resp.OrgEventResp;
import com.yu.petrescue.organization.entity.EventEntity;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants;
import com.yu.petrescue.organization.mapper.EventMapper;
import com.yu.petrescue.organization.mapper.EventParticipantMapper;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.organization.service.EventService;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * Event 服务实现。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventServiceImpl extends ServiceImpl<EventMapper, EventEntity> implements EventService {

    private static final int EVENT_STATUS_PENDING = 0;
    private static final int EVENT_STATUS_ONGOING = 1;
    private static final int EVENT_STATUS_FINISHED = 2;
    private static final int EVENT_STATUS_CANCELLED = 3;
    private static final int EVENT_TYPE_GENERAL = 0;
    private static final int EVENT_TYPE_VOLUNTEER = 1;
    private static final int EVENT_TYPE_ADOPTION = 2;
    private static final int PARTICIPANT_STATUS_APPLIED = 0;
    private static final int VOLUNTEER_STATUS_ACTIVE = 0;
    private static final String DEFAULT_ROLE_NAME = "attendee";
    private static final String VOLUNTEER_ROLE_NAME = "volunteer";

    private final OrganizationAdminService organizationAdminService;
    private final EventParticipantMapper eventParticipantMapper;
    private final OrganizationMapper organizationMapper;
    private final MinioStorageService minioStorageService;
    private final VolunteerMapper volunteerMapper;

    @Override
    public IPage<AppEventResp> appPage(Long userId, AppEventPageReq req) {
        LambdaQueryWrapper<EventEntity> wrapper = new LambdaQueryWrapper<EventEntity>()
                .orderByAsc(EventEntity::getStartAt)
                .orderByDesc(EventEntity::getId);
        if (req.getStatus() != null) {
            wrapper.eq(EventEntity::getStatus, req.getStatus());
        } else {
            wrapper.ne(EventEntity::getStatus, EVENT_STATUS_CANCELLED);
        }
        if (req.getEventType() != null) {
            wrapper.eq(EventEntity::getEventType, req.getEventType());
        }
        if (StringUtils.hasText(req.getKeyword())) {
            String keyword = req.getKeyword().trim();
            wrapper.and(item -> item.like(EventEntity::getTitle, keyword)
                    .or()
                    .like(EventEntity::getLocation, keyword));
        }
        IPage<EventEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        return toAppPage(page, userId);
    }

    @Override
    public AppEventResp appDetail(Long userId, Long eventId) {
        EventEntity event = getById(eventId);
        if (event == null) {
            throw exception(OrganizationErrorCodeConstants.EVENT_NOT_FOUND);
        }
        Set<Long> organizationIds = Set.of(event.getOrganizationId());
        return toAppResp(event, loadOrganizationMap(organizationIds), loadParticipantCountMap(Set.of(event.getId())),
                loadUserParticipantMap(userId, Set.of(event.getId())), loadActiveVolunteerOrganizationIds(userId, organizationIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppEventResp appJoin(Long userId, Long eventId, AppEventJoinReq req) {
        EventEntity event = getById(eventId);
        if (event == null) {
            throw exception(OrganizationErrorCodeConstants.EVENT_NOT_FOUND);
        }
        if (!isJoinable(event)) {
            throw exception(OrganizationErrorCodeConstants.EVENT_NOT_JOINABLE);
        }
        EventParticipantEntity existing = selectParticipant(eventId, userId);
        if (existing != null) {
            throw exception(OrganizationErrorCodeConstants.EVENT_ALREADY_JOINED);
        }
        requireActiveVolunteerIfNeeded(event, userId);
        EventParticipantEntity participant = new EventParticipantEntity();
        participant.setEventId(eventId);
        participant.setUserId(userId);
        participant.setRoleName(resolveJoinRole(event, req));
        participant.setStatus(PARTICIPANT_STATUS_APPLIED);
        participant.setJoinedAt(LocalDateTime.now());
        participant.setRemark(StringUtils.hasText(req.getRemark()) ? req.getRemark().trim() : null);
        eventParticipantMapper.insert(participant);
        log.info("用户报名公益活动，userId={}，eventId={}，participantId={}", userId, eventId, participant.getId());
        return appDetail(userId, eventId);
    }

    @Override
    public IPage<OrgEventResp> orgPage(Long operatorId, OrgEventPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        LambdaQueryWrapper<EventEntity> wrapper = new LambdaQueryWrapper<EventEntity>()
                .eq(EventEntity::getOrganizationId, req.getOrganizationId())
                .orderByDesc(EventEntity::getStartAt)
                .orderByDesc(EventEntity::getId);
        if (req.getStatus() != null) {
            wrapper.eq(EventEntity::getStatus, req.getStatus());
        }
        if (req.getEventType() != null) {
            wrapper.eq(EventEntity::getEventType, req.getEventType());
        }
        if (StringUtils.hasText(req.getKeyword())) {
            String keyword = req.getKeyword().trim();
            wrapper.and(item -> item.like(EventEntity::getTitle, keyword)
                    .or()
                    .like(EventEntity::getLocation, keyword)
                    .or()
                    .like(EventEntity::getDescription, keyword)
                    .or()
                    .like(EventEntity::getContentHtml, keyword));
        }
        IPage<EventEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        return toOrgPage(page);
    }

    @Override
    public OrgEventResp orgDetail(Long operatorId, Long eventId, Long organizationId) {
        checkOrganizationAccess(operatorId, organizationId);
        EventEntity event = getOrgEvent(eventId, organizationId);
        return toOrgResp(event, loadParticipantStatusCountMap(Set.of(eventId)).getOrDefault(eventId, Collections.emptyMap()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgEventResp orgCreate(Long operatorId, OrgEventSaveReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateEventSave(req);
        EventEntity event = new EventEntity();
        fillEvent(event, req);
        event.setStatus(req.getStatus() == null ? EVENT_STATUS_PENDING : req.getStatus());
        save(event);
        log.info("机构创建公益活动，operatorId={}，organizationId={}，eventId={}", operatorId, req.getOrganizationId(), event.getId());
        return toOrgResp(event, Collections.emptyMap());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgEventResp orgUpdate(Long operatorId, Long eventId, OrgEventSaveReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateEventSave(req);
        EventEntity event = getOrgEvent(eventId, req.getOrganizationId());
        fillEvent(event, req);
        if (req.getStatus() != null) {
            validateEventStatus(req.getStatus());
            event.setStatus(req.getStatus());
        }
        updateById(event);
        log.info("机构更新公益活动，operatorId={}，organizationId={}，eventId={}", operatorId, req.getOrganizationId(), eventId);
        return toOrgResp(getById(eventId), loadParticipantStatusCountMap(Set.of(eventId)).getOrDefault(eventId, Collections.emptyMap()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgEventResp orgUpdateStatus(Long operatorId, Long eventId, OrgEventStatusReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateEventStatus(req.getStatus());
        EventEntity event = getOrgEvent(eventId, req.getOrganizationId());
        event.setStatus(req.getStatus());
        updateById(event);
        log.info("机构更新活动状态，operatorId={}，organizationId={}，eventId={}，status={}",
                operatorId, req.getOrganizationId(), eventId, req.getStatus());
        return toOrgResp(getById(eventId), loadParticipantStatusCountMap(Set.of(eventId)).getOrDefault(eventId, Collections.emptyMap()));
    }

    private IPage<AppEventResp> toAppPage(IPage<EventEntity> page, Long userId) {
        Page<AppEventResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Set<Long> eventIds = page.getRecords().stream().map(EventEntity::getId).collect(Collectors.toSet());
        Set<Long> organizationIds = page.getRecords().stream().map(EventEntity::getOrganizationId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(organizationIds);
        Map<Long, Long> participantCountMap = loadParticipantCountMap(eventIds);
        Map<Long, EventParticipantEntity> userParticipantMap = loadUserParticipantMap(userId, eventIds);
        Set<Long> activeVolunteerOrganizationIds = loadActiveVolunteerOrganizationIds(userId, organizationIds);
        result.setRecords(page.getRecords().stream()
                .map(event -> toAppResp(event, organizationMap, participantCountMap, userParticipantMap, activeVolunteerOrganizationIds))
                .toList());
        return result;
    }

    private IPage<OrgEventResp> toOrgPage(IPage<EventEntity> page) {
        Page<OrgEventResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Set<Long> eventIds = page.getRecords().stream().map(EventEntity::getId).collect(Collectors.toSet());
        Map<Long, Map<Integer, Long>> countMap = loadParticipantStatusCountMap(eventIds);
        result.setRecords(page.getRecords().stream()
                .map(event -> toOrgResp(event, countMap.getOrDefault(event.getId(), Collections.emptyMap())))
                .toList());
        return result;
    }

    private AppEventResp toAppResp(EventEntity event,
                                   Map<Long, OrganizationEntity> organizationMap,
                                   Map<Long, Long> participantCountMap,
                                   Map<Long, EventParticipantEntity> userParticipantMap,
                                   Set<Long> activeVolunteerOrganizationIds) {
        AppEventResp resp = new AppEventResp();
        resp.setId(event.getId());
        resp.setOrganizationId(event.getOrganizationId());
        OrganizationEntity organization = organizationMap.get(event.getOrganizationId());
        resp.setOrganizationName(organization == null ? "救助机构" : organization.getName());
        resp.setTitle(event.getTitle());
        resp.setDescription(event.getDescription());
        resp.setContentHtml(event.getContentHtml());
        resp.setCoverImage(resolveObjectUrl(event.getCoverImage()));
        resp.setLocation(event.getLocation());
        resp.setEventType(event.getEventType());
        resp.setEventTypeText(eventTypeText(event.getEventType()));
        resp.setStartAt(event.getStartAt());
        resp.setEndAt(event.getEndAt());
        resp.setVolunteersNeeded(event.getVolunteersNeeded());
        resp.setDonationGoal(event.getDonationGoal());
        resp.setStatus(event.getStatus());
        resp.setStatusText(eventStatusText(event.getStatus()));
        resp.setParticipantCount(participantCountMap.getOrDefault(event.getId(), 0L));
        EventParticipantEntity participant = userParticipantMap.get(event.getId());
        resp.setJoined(participant != null);
        if (participant != null) {
            resp.setParticipantStatus(participant.getStatus());
            resp.setParticipantStatusText(participantStatusText(participant.getStatus()));
        }
        fillJoinState(resp, event, participant, activeVolunteerOrganizationIds);
        return resp;
    }

    private OrgEventResp toOrgResp(EventEntity event, Map<Integer, Long> participantStatusCountMap) {
        OrgEventResp resp = new OrgEventResp();
        resp.setId(event.getId());
        resp.setOrganizationId(event.getOrganizationId());
        resp.setTitle(event.getTitle());
        resp.setDescription(event.getDescription());
        resp.setContentHtml(event.getContentHtml());
        resp.setCoverImage(resolveObjectUrl(event.getCoverImage()));
        resp.setCoverImageObjectName(event.getCoverImage());
        resp.setLocation(event.getLocation());
        resp.setEventType(event.getEventType());
        resp.setEventTypeText(eventTypeText(event.getEventType()));
        resp.setStartAt(event.getStartAt());
        resp.setEndAt(event.getEndAt());
        resp.setVolunteersNeeded(event.getVolunteersNeeded());
        resp.setDonationGoal(event.getDonationGoal());
        resp.setStatus(event.getStatus());
        resp.setStatusText(eventStatusText(event.getStatus()));
        resp.setAppliedCount(participantStatusCountMap.getOrDefault(0, 0L));
        resp.setApprovedCount(participantStatusCountMap.getOrDefault(1, 0L));
        resp.setAttendedCount(participantStatusCountMap.getOrDefault(3, 0L));
        resp.setCreatedAt(event.getCreatedAt());
        resp.setUpdatedAt(event.getUpdatedAt());
        return resp;
    }

    private Map<Long, OrganizationEntity> loadOrganizationMap(Set<Long> organizationIds) {
        if (CollectionUtils.isEmpty(organizationIds)) {
            return Collections.emptyMap();
        }
        return organizationMapper.selectList(new LambdaQueryWrapper<OrganizationEntity>()
                        .in(OrganizationEntity::getId, organizationIds))
                .stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, Long> loadParticipantCountMap(Set<Long> eventIds) {
        if (CollectionUtils.isEmpty(eventIds)) {
            return Collections.emptyMap();
        }
        return eventParticipantMapper.selectList(new LambdaQueryWrapper<EventParticipantEntity>()
                        .in(EventParticipantEntity::getEventId, eventIds))
                .stream()
                .collect(Collectors.groupingBy(EventParticipantEntity::getEventId, Collectors.counting()));
    }

    private Map<Long, Map<Integer, Long>> loadParticipantStatusCountMap(Set<Long> eventIds) {
        if (CollectionUtils.isEmpty(eventIds)) {
            return Collections.emptyMap();
        }
        return eventParticipantMapper.selectList(new LambdaQueryWrapper<EventParticipantEntity>()
                        .in(EventParticipantEntity::getEventId, eventIds))
                .stream()
                .collect(Collectors.groupingBy(EventParticipantEntity::getEventId,
                        Collectors.groupingBy(EventParticipantEntity::getStatus, Collectors.counting())));
    }

    private Map<Long, EventParticipantEntity> loadUserParticipantMap(Long userId, Set<Long> eventIds) {
        if (userId == null || CollectionUtils.isEmpty(eventIds)) {
            return Collections.emptyMap();
        }
        return eventParticipantMapper.selectList(new LambdaQueryWrapper<EventParticipantEntity>()
                        .eq(EventParticipantEntity::getUserId, userId)
                        .in(EventParticipantEntity::getEventId, eventIds))
                .stream()
                .collect(Collectors.toMap(EventParticipantEntity::getEventId, Function.identity(), (left, right) -> left));
    }

    private Set<Long> loadActiveVolunteerOrganizationIds(Long userId, Set<Long> organizationIds) {
        if (userId == null || CollectionUtils.isEmpty(organizationIds)) {
            return Collections.emptySet();
        }
        return volunteerMapper.selectList(new LambdaQueryWrapper<VolunteerEntity>()
                        .eq(VolunteerEntity::getUserId, userId)
                        .eq(VolunteerEntity::getStatus, VOLUNTEER_STATUS_ACTIVE)
                        .in(VolunteerEntity::getOrganizationId, organizationIds))
                .stream()
                .map(VolunteerEntity::getOrganizationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private EventParticipantEntity selectParticipant(Long eventId, Long userId) {
        return eventParticipantMapper.selectOne(new LambdaQueryWrapper<EventParticipantEntity>()
                .eq(EventParticipantEntity::getEventId, eventId)
                .eq(EventParticipantEntity::getUserId, userId)
                .last("LIMIT 1"));
    }

    private EventEntity getOrgEvent(Long eventId, Long organizationId) {
        EventEntity event = getById(eventId);
        if (event == null || !Objects.equals(event.getOrganizationId(), organizationId)) {
            throw exception(OrganizationErrorCodeConstants.EVENT_NOT_FOUND);
        }
        return event;
    }

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_FORBIDDEN);
        }
    }

    private void fillEvent(EventEntity event, OrgEventSaveReq req) {
        event.setOrganizationId(req.getOrganizationId());
        event.setTitle(req.getTitle().trim());
        event.setDescription(StringUtils.hasText(req.getDescription()) ? req.getDescription().trim() : null);
        event.setContentHtml(StringUtils.hasText(req.getContentHtml()) ? req.getContentHtml().trim() : null);
        event.setCoverImage(StringUtils.hasText(req.getCoverImage()) ? req.getCoverImage().trim() : null);
        event.setLocation(StringUtils.hasText(req.getLocation()) ? req.getLocation().trim() : null);
        event.setEventType(req.getEventType() == null ? EVENT_TYPE_GENERAL : req.getEventType());
        event.setStartAt(req.getStartAt());
        event.setEndAt(req.getEndAt());
        event.setVolunteersNeeded(req.getVolunteersNeeded() == null ? 0 : Math.max(req.getVolunteersNeeded(), 0));
        event.setDonationGoal(req.getDonationGoal() == null ? BigDecimal.ZERO : req.getDonationGoal().max(BigDecimal.ZERO));
    }

    private void validateEventSave(OrgEventSaveReq req) {
        if (req.getEndAt().isBefore(req.getStartAt())) {
            throw exception(OrganizationErrorCodeConstants.EVENT_TIME_INVALID);
        }
        if (req.getStatus() != null) {
            validateEventStatus(req.getStatus());
        }
        if (req.getEventType() != null) {
            validateEventType(req.getEventType());
        }
    }

    private void validateEventStatus(Integer status) {
        if (status == null || status < EVENT_STATUS_PENDING || status > EVENT_STATUS_CANCELLED) {
            throw exception(OrganizationErrorCodeConstants.EVENT_STATUS_INVALID);
        }
    }

    private void validateEventType(Integer eventType) {
        if (eventType == null || eventType < EVENT_TYPE_GENERAL || eventType > EVENT_TYPE_ADOPTION) {
            throw exception(OrganizationErrorCodeConstants.EVENT_TYPE_INVALID);
        }
    }

    private String resolveJoinRole(EventEntity event, AppEventJoinReq req) {
        if (StringUtils.hasText(req.getRoleName())) {
            return req.getRoleName().trim();
        }
        return Objects.equals(event.getEventType(), EVENT_TYPE_VOLUNTEER) ? VOLUNTEER_ROLE_NAME : DEFAULT_ROLE_NAME;
    }

    /**
     * 志愿服务活动只允许本机构已通过的志愿者报名，避免普通用户绕过志愿者审核产生工时记录。
     */
    private void requireActiveVolunteerIfNeeded(EventEntity event, Long userId) {
        if (!Objects.equals(event.getEventType(), EVENT_TYPE_VOLUNTEER)) {
            return;
        }
        VolunteerEntity volunteer = volunteerMapper.selectOne(new LambdaQueryWrapper<VolunteerEntity>()
                .eq(VolunteerEntity::getUserId, userId)
                .eq(VolunteerEntity::getOrganizationId, event.getOrganizationId())
                .eq(VolunteerEntity::getStatus, VOLUNTEER_STATUS_ACTIVE)
                .last("LIMIT 1"));
        if (volunteer == null) {
            throw exception(OrganizationErrorCodeConstants.EVENT_VOLUNTEER_REQUIRED);
        }
    }

    private void fillJoinState(AppEventResp resp, EventEntity event, EventParticipantEntity participant,
                               Set<Long> activeVolunteerOrganizationIds) {
        if (participant != null) {
            resp.setCanJoin(false);
            resp.setJoinTip(resp.getParticipantStatusText() == null ? "已报名" : resp.getParticipantStatusText());
            return;
        }
        if (!isJoinable(event)) {
            resp.setCanJoin(false);
            resp.setJoinTip(Objects.equals(event.getStatus(), EVENT_STATUS_CANCELLED) ? "活动已取消" : "活动暂不能报名");
            return;
        }
        if (Objects.equals(event.getEventType(), EVENT_TYPE_VOLUNTEER)
                && !activeVolunteerOrganizationIds.contains(event.getOrganizationId())) {
            resp.setCanJoin(false);
            resp.setJoinTip("需先成为该机构志愿者");
            return;
        }
        resp.setCanJoin(true);
        resp.setJoinTip("可报名");
    }

    private boolean isJoinable(EventEntity event) {
        return (Objects.equals(event.getStatus(), EVENT_STATUS_PENDING) || Objects.equals(event.getStatus(), EVENT_STATUS_ONGOING))
                && event.getEndAt() != null
                && event.getEndAt().isAfter(LocalDateTime.now());
    }

    private String eventStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case EVENT_STATUS_PENDING -> "未开始";
            case EVENT_STATUS_ONGOING -> "进行中";
            case EVENT_STATUS_FINISHED -> "已结束";
            case EVENT_STATUS_CANCELLED -> "已取消";
            default -> "未知";
        };
    }

    private String eventTypeText(Integer eventType) {
        if (eventType == null) {
            return "普通公益";
        }
        return switch (eventType) {
            case EVENT_TYPE_GENERAL -> "普通公益";
            case EVENT_TYPE_VOLUNTEER -> "志愿服务";
            case EVENT_TYPE_ADOPTION -> "领养宣传";
            default -> "未知";
        };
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

    private String resolveObjectUrl(String objectNameOrUrl) {
        if (!StringUtils.hasText(objectNameOrUrl)) {
            return null;
        }
        String value = objectNameOrUrl.trim();
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            return value;
        }
        try {
            return minioStorageService.getPresignedUrl(value, 24);
        } catch (RuntimeException ex) {
            log.warn("活动图片预览地址生成失败，objectName={}", value);
            return null;
        }
    }
}
