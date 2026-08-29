package com.yu.petrescue.organization.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;
import com.yu.petrescue.adoption.mapper.AdoptionApplicationMapper;
import com.yu.petrescue.adoption.mapper.AdoptionCheckinMapper;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.mapper.AnimalMapper;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import com.yu.petrescue.chat.mapper.ChatSessionMapper;
import com.yu.petrescue.organization.dto.resp.OrgDashboardSummaryResp;
import com.yu.petrescue.organization.entity.EventEntity;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants;
import com.yu.petrescue.organization.mapper.EventMapper;
import com.yu.petrescue.organization.mapper.EventParticipantMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationDashboardService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerApplicationMapper;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 机构端工作台服务实现。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationDashboardServiceImpl implements OrganizationDashboardService {

    private static final int ANIMAL_STATUS_ADOPTABLE = 1;
    private static final int ADOPTION_STATUS_PENDING = 0;
    private static final int ADOPTION_STATUS_APPROVED = 5;
    private static final int CHAT_STATUS_ACTIVE = 1;
    private static final int VOLUNTEER_APPLICATION_STATUS_PENDING = 0;
    private static final int VOLUNTEER_STATUS_ACTIVE = 0;
    private static final int EVENT_PARTICIPANT_STATUS_PENDING = 0;
    private static final int RECENT_LIMIT = 5;
    private static final int TREND_DAYS = 7;

    private final OrganizationAdminService organizationAdminService;
    private final AnimalMapper animalMapper;
    private final AdoptionApplicationMapper adoptionApplicationMapper;
    private final AdoptionCheckinMapper adoptionCheckinMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final VolunteerApplicationMapper volunteerApplicationMapper;
    private final VolunteerMapper volunteerMapper;
    private final EventMapper eventMapper;
    private final EventParticipantMapper eventParticipantMapper;
    private final UserMapper userMapper;

    @Override
    public OrgDashboardSummaryResp summary(Long operatorId, Long organizationId) {
        checkOrganizationAccess(operatorId, organizationId);
        log.debug("查询机构端工作台汇总，operatorId={}，organizationId={}", operatorId, organizationId);

        List<AnimalEntity> animals = animalMapper.selectList(Wrappers.<AnimalEntity>lambdaQuery()
                .eq(AnimalEntity::getOrganizationId, organizationId));
        List<AdoptionApplicationEntity> applications = adoptionApplicationMapper.selectList(
                Wrappers.<AdoptionApplicationEntity>lambdaQuery()
                        .eq(AdoptionApplicationEntity::getOrganizationId, organizationId));
        List<ChatSessionEntity> sessions = chatSessionMapper.selectList(Wrappers.<ChatSessionEntity>lambdaQuery()
                .eq(ChatSessionEntity::getOrganizationId, organizationId));
        List<VolunteerApplicationEntity> volunteerApplications = volunteerApplicationMapper.selectList(
                Wrappers.<VolunteerApplicationEntity>lambdaQuery()
                        .eq(VolunteerApplicationEntity::getOrganizationId, organizationId));
        List<VolunteerEntity> volunteers = volunteerMapper.selectList(Wrappers.<VolunteerEntity>lambdaQuery()
                .eq(VolunteerEntity::getOrganizationId, organizationId));
        List<EventEntity> events = eventMapper.selectList(Wrappers.<EventEntity>lambdaQuery()
                .eq(EventEntity::getOrganizationId, organizationId));
        List<EventParticipantEntity> eventParticipants = loadEventParticipants(events);
        List<AdoptionCheckinEntity> checkins = loadCheckins(applications);
        Map<Long, UserEntity> userMap = loadUserMap(applications, sessions);
        Map<Long, AnimalEntity> animalMap = animals.stream()
                .collect(Collectors.toMap(AnimalEntity::getId, Function.identity(), (left, right) -> left));

        OrgDashboardSummaryResp resp = new OrgDashboardSummaryResp();
        OrgDashboardSummaryResp.Metrics metrics = buildMetrics(animals, applications, sessions,
                volunteerApplications, volunteers, events, eventParticipants, checkins);
        resp.setMetrics(metrics);
        resp.setTodoList(buildTodoList(metrics));
        resp.setAdoptionTrend(buildTrend(animals, applications));
        resp.setAnimalStatusDistribution(buildAnimalDistribution(animals));
        resp.setAdoptionFunnel(buildAdoptionFunnel(applications));
        resp.setRecentAdoptions(buildRecentAdoptions(applications, animalMap, userMap, organizationId));
        resp.setRecentChats(buildRecentChats(sessions, userMap, organizationId));
        resp.setRecentCheckins(buildRecentCheckins(checkins, applications, animalMap, userMap, organizationId));
        return resp;
    }

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(OrganizationErrorCodeConstants.ORGANIZATION_FORBIDDEN);
        }
    }

    private OrgDashboardSummaryResp.Metrics buildMetrics(List<AnimalEntity> animals,
                                                         List<AdoptionApplicationEntity> applications,
                                                         List<ChatSessionEntity> sessions,
                                                         List<VolunteerApplicationEntity> volunteerApplications,
                                                         List<VolunteerEntity> volunteers,
                                                         List<EventEntity> events,
                                                         List<EventParticipantEntity> eventParticipants,
                                                         List<AdoptionCheckinEntity> checkins) {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        OrgDashboardSummaryResp.Metrics metrics = new OrgDashboardSummaryResp.Metrics();
        metrics.setTotalAnimals((long) animals.size());
        metrics.setPublishedAnimals(count(animals, item -> Objects.equals(item.getStatus(), ANIMAL_STATUS_ADOPTABLE)));
        metrics.setPendingAdoptions(count(applications, item -> Objects.equals(item.getCurrentStatus(), ADOPTION_STATUS_PENDING)));
        metrics.setMonthApprovedAdoptions(count(applications, item ->
                Objects.equals(item.getCurrentStatus(), ADOPTION_STATUS_APPROVED)
                        && item.getUpdatedAt() != null
                        && !item.getUpdatedAt().isBefore(monthStart)));
        metrics.setActiveChats(count(sessions, item -> Objects.equals(item.getStatus(), CHAT_STATUS_ACTIVE)));
        metrics.setPendingChats(count(sessions, item -> Objects.equals(item.getStatus(), CHAT_STATUS_ACTIVE)
                && item.getLastMessageId() != null));
        metrics.setPendingCheckins(count(checkins, item -> item.getRemark() == null || item.getRemark().startsWith("用户提交")));
        metrics.setPendingVolunteerApplications(count(volunteerApplications,
                item -> Objects.equals(item.getStatus(), VOLUNTEER_APPLICATION_STATUS_PENDING)));
        metrics.setActiveVolunteers(count(volunteers, item -> Objects.equals(item.getStatus(), VOLUNTEER_STATUS_ACTIVE)));
        metrics.setActiveEvents(count(events, item -> Objects.equals(item.getStatus(), 0) || Objects.equals(item.getStatus(), 1)));
        metrics.setPendingEventParticipants(count(eventParticipants,
                item -> Objects.equals(item.getStatus(), EVENT_PARTICIPANT_STATUS_PENDING)));
        long totalFinished = applications.stream()
                .filter(item -> item.getCurrentStatus() != null && item.getCurrentStatus() >= ADOPTION_STATUS_APPROVED)
                .count();
        long approved = applications.stream()
                .filter(item -> Objects.equals(item.getCurrentStatus(), ADOPTION_STATUS_APPROVED))
                .count();
        metrics.setAdoptionRate(totalFinished == 0 ? BigDecimal.ZERO :
                BigDecimal.valueOf(approved * 100D / totalFinished).setScale(1, RoundingMode.HALF_UP));
        return metrics;
    }

    private List<OrgDashboardSummaryResp.TodoItem> buildTodoList(OrgDashboardSummaryResp.Metrics metrics) {
        List<OrgDashboardSummaryResp.TodoItem> items = new ArrayList<>();
        items.add(todo("adoption", "领养申请待审核", "需要尽快完成初审，避免用户等待过久",
                metrics.getPendingAdoptions(), "/adoptions", "warning"));
        items.add(todo("chat", "咨询会话待跟进", "查看近期活跃咨询并及时回复用户问题",
                metrics.getActiveChats(), "/chats", "primary"));
        items.add(todo("checkin", "回访记录待查看", "关注试养和已领养后的反馈状态",
                metrics.getPendingCheckins(), "/checkins", "success"));
        items.add(todo("volunteer", "志愿者申请待审核", "筛选可参与活动和日常照护的志愿者",
                metrics.getPendingVolunteerApplications(), "/volunteers", "info"));
        items.add(todo("event", "活动报名待审核", "处理公益活动报名，及时确认参与人员",
                metrics.getPendingEventParticipants(), "/events", "primary"));
        return items;
    }

    private OrgDashboardSummaryResp.TodoItem todo(String key, String title, String description,
                                                  Long count, String routePath, String level) {
        OrgDashboardSummaryResp.TodoItem item = new OrgDashboardSummaryResp.TodoItem();
        item.setKey(key);
        item.setTitle(title);
        item.setDescription(description);
        item.setCount(count == null ? 0L : count);
        item.setRoutePath(routePath);
        item.setLevel(level);
        return item;
    }

    private List<OrgDashboardSummaryResp.TrendItem> buildTrend(List<AnimalEntity> animals,
                                                               List<AdoptionApplicationEntity> applications) {
        LocalDate today = LocalDate.now();
        List<OrgDashboardSummaryResp.TrendItem> trend = new ArrayList<>();
        for (int i = TREND_DAYS - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.atTime(LocalTime.MAX);
            OrgDashboardSummaryResp.TrendItem item = new OrgDashboardSummaryResp.TrendItem();
            item.setDate(date);
            item.setAdoptions(count(applications, app -> app.getApplyAt() != null
                    && !app.getApplyAt().isBefore(start)
                    && !app.getApplyAt().isAfter(end)));
            item.setNewAnimals(count(animals, animal -> animal.getCreatedAt() != null
                    && !animal.getCreatedAt().isBefore(start)
                    && !animal.getCreatedAt().isAfter(end)));
            trend.add(item);
        }
        return trend;
    }

    private List<OrgDashboardSummaryResp.DistributionItem> buildAnimalDistribution(List<AnimalEntity> animals) {
        Map<Integer, Long> countMap = animals.stream()
                .collect(Collectors.groupingBy(AnimalEntity::getStatus, LinkedHashMap::new, Collectors.counting()));
        return List.of(
                distribution(0, "草稿", countMap.getOrDefault(0, 0L)),
                distribution(1, "可领养", countMap.getOrDefault(1, 0L)),
                distribution(2, "已预定", countMap.getOrDefault(2, 0L)),
                distribution(3, "试养中", countMap.getOrDefault(3, 0L)),
                distribution(4, "已领养", countMap.getOrDefault(4, 0L)),
                distribution(5, "已下架", countMap.getOrDefault(5, 0L))
        );
    }

    private List<OrgDashboardSummaryResp.DistributionItem> buildAdoptionFunnel(List<AdoptionApplicationEntity> applications) {
        Map<Integer, Long> countMap = applications.stream()
                .collect(Collectors.groupingBy(AdoptionApplicationEntity::getCurrentStatus, LinkedHashMap::new, Collectors.counting()));
        return List.of(
                distribution(0, "待审核", countMap.getOrDefault(0, 0L)),
                distribution(1, "已预约", countMap.getOrDefault(1, 0L)),
                distribution(2, "面谈中", countMap.getOrDefault(2, 0L)),
                distribution(3, "试养中", countMap.getOrDefault(3, 0L)),
                distribution(4, "待确认", countMap.getOrDefault(4, 0L)),
                distribution(5, "已通过", countMap.getOrDefault(5, 0L))
        );
    }

    private OrgDashboardSummaryResp.DistributionItem distribution(Integer code, String label, Long value) {
        OrgDashboardSummaryResp.DistributionItem item = new OrgDashboardSummaryResp.DistributionItem();
        item.setCode(code);
        item.setLabel(label);
        item.setValue(value == null ? 0L : value);
        return item;
    }

    private List<OrgDashboardSummaryResp.RecentItem> buildRecentAdoptions(List<AdoptionApplicationEntity> applications,
                                                                          Map<Long, AnimalEntity> animalMap,
                                                                          Map<Long, UserEntity> userMap,
                                                                          Long organizationId) {
        return applications.stream()
                .sorted(Comparator.comparing(AdoptionApplicationEntity::getApplyAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(item -> {
                    AnimalEntity animal = animalMap.get(item.getAnimalId());
                    UserEntity user = userMap.get(item.getUserId());
                    return recent(item.getId(),
                            animal == null ? "未知动物" : animal.getName(),
                            userLabel(user, item.getUserId()),
                            adoptionStatusText(item.getCurrentStatus()),
                            item.getApplyAt(),
                            "/adoptions/" + item.getId() + "?orgId=" + organizationId);
                })
                .toList();
    }

    private List<OrgDashboardSummaryResp.RecentItem> buildRecentChats(List<ChatSessionEntity> sessions,
                                                                      Map<Long, UserEntity> userMap,
                                                                      Long organizationId) {
        return sessions.stream()
                .sorted(Comparator.comparing(ChatSessionEntity::getLastMessageAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(item -> recent(item.getId(),
                        userLabel(userMap.get(item.getCreatedBy()), item.getCreatedBy()),
                        item.getLastMessagePreview() == null ? "暂无消息内容" : item.getLastMessagePreview(),
                        Objects.equals(item.getStatus(), CHAT_STATUS_ACTIVE) ? "进行中" : "已关闭",
                        item.getLastMessageAt() == null ? item.getCreatedAt() : item.getLastMessageAt(),
                        "/chats/" + item.getId() + "?orgId=" + organizationId))
                .toList();
    }

    private List<OrgDashboardSummaryResp.RecentItem> buildRecentCheckins(List<AdoptionCheckinEntity> checkins,
                                                                         List<AdoptionApplicationEntity> applications,
                                                                         Map<Long, AnimalEntity> animalMap,
                                                                         Map<Long, UserEntity> userMap,
                                                                         Long organizationId) {
        Map<Long, AdoptionApplicationEntity> applicationMap = applications.stream()
                .collect(Collectors.toMap(AdoptionApplicationEntity::getId, Function.identity(), (left, right) -> left));
        return checkins.stream()
                .sorted(Comparator.comparing(AdoptionCheckinEntity::getCheckAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(item -> {
                    AdoptionApplicationEntity application = applicationMap.get(item.getApplicationId());
                    AnimalEntity animal = application == null ? null : animalMap.get(application.getAnimalId());
                    UserEntity user = application == null ? null : userMap.get(application.getUserId());
                    return recent(item.getId(),
                            animal == null ? "未知动物" : animal.getName(),
                            userLabel(user, application == null ? null : application.getUserId()),
                            item.getRating() == null ? "未评分" : item.getRating() + " 分",
                            item.getCheckAt(),
                            "/checkins?applicationId=" + item.getApplicationId() + "&orgId=" + organizationId);
                })
                .toList();
    }

    private OrgDashboardSummaryResp.RecentItem recent(Long id, String title, String subtitle,
                                                      String statusText, LocalDateTime time, String routePath) {
        OrgDashboardSummaryResp.RecentItem item = new OrgDashboardSummaryResp.RecentItem();
        item.setId(id);
        item.setTitle(title);
        item.setSubtitle(subtitle);
        item.setStatusText(statusText);
        item.setTime(time);
        item.setRoutePath(routePath);
        return item;
    }

    private List<AdoptionCheckinEntity> loadCheckins(List<AdoptionApplicationEntity> applications) {
        if (CollectionUtils.isEmpty(applications)) {
            return Collections.emptyList();
        }
        List<Long> applicationIds = applications.stream().map(AdoptionApplicationEntity::getId).toList();
        return adoptionCheckinMapper.selectList(Wrappers.<AdoptionCheckinEntity>lambdaQuery()
                .in(AdoptionCheckinEntity::getApplicationId, applicationIds));
    }

    private List<EventParticipantEntity> loadEventParticipants(List<EventEntity> events) {
        if (CollectionUtils.isEmpty(events)) {
            return Collections.emptyList();
        }
        List<Long> eventIds = events.stream().map(EventEntity::getId).toList();
        return eventParticipantMapper.selectList(Wrappers.<EventParticipantEntity>lambdaQuery()
                .in(EventParticipantEntity::getEventId, eventIds));
    }

    private Map<Long, UserEntity> loadUserMap(List<AdoptionApplicationEntity> applications,
                                              List<ChatSessionEntity> sessions) {
        Set<Long> userIds = new java.util.HashSet<>();
        applications.stream().map(AdoptionApplicationEntity::getUserId).filter(Objects::nonNull).forEach(userIds::add);
        sessions.stream().map(ChatSessionEntity::getCreatedBy).filter(Objects::nonNull).forEach(userIds::add);
        if (CollectionUtils.isEmpty(userIds)) {
            return new HashMap<>();
        }
        return userMapper.selectList(Wrappers.<UserEntity>lambdaQuery().in(UserEntity::getId, userIds))
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity(), (left, right) -> left));
    }

    private String userLabel(UserEntity user, Long userId) {
        if (user == null) {
            return userId == null ? "未知用户" : "用户 #" + userId;
        }
        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername();
        }
        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            return user.getPhone();
        }
        return "用户 #" + user.getId();
    }

    private String adoptionStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已预约";
            case 2 -> "面谈中";
            case 3 -> "试养中";
            case 4 -> "待确认";
            case 5 -> "已通过";
            case 6 -> "已拒绝";
            case 7 -> "已取消";
            default -> "未知";
        };
    }

    private <T> long count(List<T> list, java.util.function.Predicate<T> predicate) {
        if (CollectionUtils.isEmpty(list)) {
            return 0L;
        }
        return list.stream().filter(predicate).count();
    }
}
