package com.yu.petrescue.volunteer.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.common.util.GeoDistanceUtil;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.user.mapper.UserProfileMapper;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerApplyReq;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerOrganizationQueryReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerApplicationPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerAuditReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerUpdateReq;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerCenterResp;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerOrganizationResp;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerApplicationResp;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerResp;
import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.enums.VolunteerErrorCodeConstants;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import com.yu.petrescue.volunteer.service.VolunteerApplicationService;
import com.yu.petrescue.volunteer.service.VolunteerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.invalidParamException;

/**
 * 志愿者成员服务实现。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VolunteerServiceImpl extends ServiceImpl<VolunteerMapper, VolunteerEntity> implements VolunteerService {

    /**
     * 志愿者状态：活跃。
     */
    private static final int VOLUNTEER_STATUS_ACTIVE = 0;
    /**
     * 机构状态：正常。
     */
    private static final int ORGANIZATION_STATUS_ACTIVE = 1;
    /**
     * 申请状态：待审核。
     */
    private static final int APPLICATION_STATUS_PENDING = 0;
    /**
     * 申请状态：已通过。
     */
    private static final int APPLICATION_STATUS_APPROVED = 1;
    /**
     * 申请状态：已拒绝。
     */
    private static final int APPLICATION_STATUS_REJECTED = 2;
    /**
     * 志愿者状态：已退出。
     */
    private static final int VOLUNTEER_STATUS_LEFT = 1;

    private final VolunteerApplicationService volunteerApplicationService;
    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;
    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;

    /**
     * 获取用户志愿者中心数据（App端功能）
     * <p>
     * 业务步骤：
     * 1. 查询用户的志愿者成员关系列表（按加入时间倒序）
     * 2. 查询用户的志愿者申请记录列表（按申请时间倒序）
     * 3. 批量加载关联的机构信息
     * 4. 计算累计服务时长（仅统计有效时长）
     * 5. 组装响应数据，包含成员关系列表和申请记录列表
     * </p>
     */
    @Override
    public AppVolunteerCenterResp getCenterData(Long userId) {
        log.debug("开始获取用户志愿者中心数据，userId={}", userId);

        // 步骤1：查询用户的志愿者成员关系列表
        List<VolunteerEntity> memberships = this.lambdaQuery()
                .eq(VolunteerEntity::getUserId, userId)
                .orderByDesc(VolunteerEntity::getJoinedAt)
                .list();

        // 步骤2：查询用户的志愿者申请记录列表
        List<VolunteerApplicationEntity> applications = volunteerApplicationService.lambdaQuery()
                .eq(VolunteerApplicationEntity::getUserId, userId)
                .orderByDesc(VolunteerApplicationEntity::getApplyAt)
                .list();

        // 步骤3：批量加载关联的机构信息
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(memberships, applications);

        // 步骤4：计算累计服务时长（仅统计有效时长）
        int totalHours = memberships.stream()
                .map(VolunteerEntity::getTotalHours)
                .filter(Objects::nonNull)
                .filter(hours -> hours > 0)
                .reduce(0, Integer::sum);

        // 步骤5：组装响应数据
        AppVolunteerCenterResp resp = new AppVolunteerCenterResp();
        resp.setTotalHours(totalHours);
        resp.setIsVolunteer(memberships.stream()
                .anyMatch(item -> Objects.equals(item.getStatus(), VOLUNTEER_STATUS_ACTIVE)));
        resp.setMemberships(memberships.stream()
                .map(item -> toMembership(item, organizationMap))
                .toList());
        resp.setApplications(applications.stream()
                .map(item -> toApplication(item, organizationMap))
                .toList());

        log.debug("用户志愿者中心数据获取完成，userId={}，totalHours={}，memberships={}，applications={}",
                userId, totalHours, memberships.size(), applications.size());
        return resp;
    }

    /**
     * 获取可申请机构列表（App端功能）
     * <p>
     * 业务步骤：
     * 1. 查询所有状态正常的机构列表
     * 2. 批量查询用户在这些机构的成员关系
     * 3. 批量查询用户在这些机构的申请记录
     * 4. 组装每个机构的响应，标记成员关系状态、申请状态、是否可申请
     * </p>
     */
    @Override
    public List<AppVolunteerOrganizationResp> getOrganizations(Long userId, AppVolunteerOrganizationQueryReq req) {
        log.debug("开始获取可申请机构列表，userId={}", userId);

        // 步骤1：查询所有状态正常的机构列表
        List<OrganizationEntity> organizations = organizationService.lambdaQuery()
                .eq(OrganizationEntity::getStatus, ORGANIZATION_STATUS_ACTIVE)
                .orderByDesc(OrganizationEntity::getUpdatedAt)
                .list();

        if (CollectionUtils.isEmpty(organizations)) {
            return Collections.emptyList();
        }

        // 步骤2：批量查询用户在这些机构的成员关系
        Set<Long> organizationIds = organizations.stream()
                .map(OrganizationEntity::getId)
                .collect(Collectors.toSet());

        Map<Long, VolunteerEntity> membershipMap = this.lambdaQuery()
                .eq(VolunteerEntity::getUserId, userId)
                .in(VolunteerEntity::getOrganizationId, organizationIds)
                .list()
                .stream()
                .collect(Collectors.toMap(
                        VolunteerEntity::getOrganizationId,
                        Function.identity(),
                        (left, right) -> left));

        // 步骤3：批量查询用户在这些机构的申请记录（取最新的申请）
        Map<Long, VolunteerApplicationEntity> applicationMap = volunteerApplicationService.lambdaQuery()
                .eq(VolunteerApplicationEntity::getUserId, userId)
                .in(VolunteerApplicationEntity::getOrganizationId, organizationIds)
                .orderByDesc(VolunteerApplicationEntity::getApplyAt)
                .list()
                .stream()
                .collect(Collectors.toMap(
                        VolunteerApplicationEntity::getOrganizationId,
                        Function.identity(),
                        (left, right) -> left));

        // 步骤4：组装每个机构的响应
        List<AppVolunteerOrganizationResp> result = organizations.stream()
                .map(item -> toOrganizationOption(item, membershipMap.get(item.getId()), applicationMap.get(item.getId()), req))
                .sorted(organizationOptionComparator(req))
                .toList();

        log.debug("可申请机构列表获取完成，userId={}，totalOrganizations={}", userId, result.size());
        return result;
    }

    /**
     * 提交志愿者申请（App端功能）
     * <p>
     * 业务步骤：
     * 1. 校验申请理由长度（5-200字符）
     * 2. 校验申请机构是否存在且状态正常
     * 3. 校验用户是否已经是该机构的活跃志愿者
     * 4. 校验用户是否已有待审核或已通过的申请
     * 5. 创建申请记录，状态设为待审核
     * </p>
     */
    @Override
    public Long apply(Long userId, AppVolunteerApplyReq req) {
        log.info("开始提交志愿者申请，userId={}，organizationId={}", userId, req.getOrganizationId());

        // 步骤1：校验申请理由长度
        String reason = req.getReason().trim();
        if (reason.length() < 5 || reason.length() > 200) {
            throw invalidParamException("申请理由长度需在 5 到 200 个字符之间");
        }

        // 步骤2：校验申请机构是否存在且状态正常
        OrganizationEntity organization = organizationService.getById(req.getOrganizationId());
        if (organization == null || !Objects.equals(organization.getStatus(), ORGANIZATION_STATUS_ACTIVE)) {
            throw invalidParamException("申请机构不存在或暂不可申请");
        }

        // 步骤3：校验用户是否已经是该机构的活跃志愿者
        boolean activeMembershipExists = this.lambdaQuery()
                .eq(VolunteerEntity::getUserId, userId)
                .eq(VolunteerEntity::getOrganizationId, req.getOrganizationId())
                .eq(VolunteerEntity::getStatus, VOLUNTEER_STATUS_ACTIVE)
                .exists();
        if (activeMembershipExists) {
            throw invalidParamException("您已是该机构志愿者，无需重复申请");
        }

        // 步骤4：校验用户是否已有待审核或已通过的申请
        VolunteerApplicationEntity latestApplication = volunteerApplicationService.lambdaQuery()
                .eq(VolunteerApplicationEntity::getUserId, userId)
                .eq(VolunteerApplicationEntity::getOrganizationId, req.getOrganizationId())
                .orderByDesc(VolunteerApplicationEntity::getApplyAt)
                .last("LIMIT 1")
                .one();
        if (latestApplication != null
                && (Objects.equals(latestApplication.getStatus(), APPLICATION_STATUS_PENDING)
                || Objects.equals(latestApplication.getStatus(), APPLICATION_STATUS_APPROVED))) {
            throw invalidParamException("您已提交过该机构志愿者申请，请等待审核结果");
        }

        // 步骤5：创建申请记录
        VolunteerApplicationEntity entity = new VolunteerApplicationEntity();
        entity.setUserId(userId);
        entity.setOrganizationId(req.getOrganizationId());
        entity.setReason(reason);
        entity.setStatus(APPLICATION_STATUS_PENDING);
        entity.setApplyAt(LocalDateTime.now());
        volunteerApplicationService.save(entity);

        log.info("用户志愿者申请提交成功，userId={}，organizationId={}，applicationId={}",
                userId, req.getOrganizationId(), entity.getId());
        return entity.getId();
    }

    /**
     * 机构端分页查询志愿者申请。
     */
    @Override
    public IPage<OrgVolunteerApplicationResp> orgApplicationPage(Long operatorId, OrgVolunteerApplicationPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());

        List<VolunteerApplicationEntity> applications = volunteerApplicationService.lambdaQuery()
                .eq(VolunteerApplicationEntity::getOrganizationId, req.getOrganizationId())
                .eq(req.getStatus() != null, VolunteerApplicationEntity::getStatus, req.getStatus())
                .orderByDesc(VolunteerApplicationEntity::getApplyAt)
                .list();
        Map<Long, UserEntity> userMap = loadUserMapFromApplications(applications);
        Map<Long, UserProfileEntity> profileMap = loadProfileMap(userMap.keySet());

        List<OrgVolunteerApplicationResp> records = applications.stream()
                .map(item -> toOrgApplicationResp(item, userMap, profileMap))
                .filter(item -> matchesKeyword(item, req.getKeyword()))
                .toList();
        return toPage(records, req.getPageNo(), req.getPageSize());
    }

    /**
     * 机构端审核志愿者申请。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgVolunteerApplicationResp orgAuditApplication(Long operatorId, Long applicationId, OrgVolunteerAuditReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        if (!Objects.equals(req.getStatus(), APPLICATION_STATUS_APPROVED)
                && !Objects.equals(req.getStatus(), APPLICATION_STATUS_REJECTED)) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_AUDIT_STATUS_INVALID);
        }

        VolunteerApplicationEntity application = volunteerApplicationService.lambdaQuery()
                .eq(VolunteerApplicationEntity::getId, applicationId)
                .eq(VolunteerApplicationEntity::getOrganizationId, req.getOrganizationId())
                .last("LIMIT 1")
                .one();
        if (application == null) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_APPLICATION_NOT_FOUND);
        }
        if (!Objects.equals(application.getStatus(), APPLICATION_STATUS_PENDING)) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_APPLICATION_ALREADY_REVIEWED);
        }

        application.setStatus(req.getStatus());
        application.setUpdatedAt(LocalDateTime.now());
        volunteerApplicationService.updateById(application);
        log.info("机构端审核志愿者申请完成，operatorId={}，organizationId={}，applicationId={}，status={}",
                operatorId, req.getOrganizationId(), applicationId, req.getStatus());

        Map<Long, UserEntity> userMap = loadUserMap(List.of(application.getUserId()));
        Map<Long, UserProfileEntity> profileMap = loadProfileMap(userMap.keySet());
        return toOrgApplicationResp(application, userMap, profileMap);
    }

    /**
     * 机构端分页查询志愿者成员。
     */
    @Override
    public IPage<OrgVolunteerResp> orgMemberPage(Long operatorId, OrgVolunteerPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());

        List<VolunteerEntity> members = this.lambdaQuery()
                .eq(VolunteerEntity::getOrganizationId, req.getOrganizationId())
                .eq(req.getStatus() != null, VolunteerEntity::getStatus, req.getStatus())
                .orderByDesc(VolunteerEntity::getJoinedAt)
                .list();
        Map<Long, UserEntity> userMap = loadUserMapFromMembers(members);
        Map<Long, UserProfileEntity> profileMap = loadProfileMap(userMap.keySet());

        List<OrgVolunteerResp> records = members.stream()
                .map(item -> toOrgVolunteerResp(item, userMap, profileMap))
                .filter(item -> matchesKeyword(item, req.getKeyword()))
                .toList();
        return toPage(records, req.getPageNo(), req.getPageSize());
    }

    /**
     * 机构端更新志愿者成员信息。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgVolunteerResp orgUpdateMember(Long operatorId, Long memberId, OrgVolunteerUpdateReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());

        VolunteerEntity member = this.lambdaQuery()
                .eq(VolunteerEntity::getId, memberId)
                .eq(VolunteerEntity::getOrganizationId, req.getOrganizationId())
                .last("LIMIT 1")
                .one();
        if (member == null) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_MEMBER_NOT_FOUND);
        }
        if (req.getTotalHours() != null && req.getTotalHours() < 0) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_MEMBER_HOURS_INVALID);
        }
        if (req.getStatus() != null
                && !Objects.equals(req.getStatus(), VOLUNTEER_STATUS_ACTIVE)
                && !Objects.equals(req.getStatus(), VOLUNTEER_STATUS_LEFT)) {
            throw invalidParamException("志愿者状态不正确");
        }

        if (StringUtils.hasText(req.getRoleName())) {
            member.setRoleName(req.getRoleName().trim());
        }
        if (req.getTotalHours() != null) {
            member.setTotalHours(req.getTotalHours());
        }
        if (req.getStatus() != null) {
            member.setStatus(req.getStatus());
        }
        this.updateById(member);
        log.info("机构端更新志愿者成员完成，operatorId={}，organizationId={}，memberId={}",
                operatorId, req.getOrganizationId(), memberId);

        Map<Long, UserEntity> userMap = loadUserMap(List.of(member.getUserId()));
        Map<Long, UserProfileEntity> profileMap = loadProfileMap(userMap.keySet());
        return toOrgVolunteerResp(member, userMap, profileMap);
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 批量加载机构信息
     * <p>
     * 从成员关系和申请记录中提取所有机构ID，批量查询机构信息并返回映射。
     * </p>
     */
    private Map<Long, OrganizationEntity> loadOrganizationMap(List<VolunteerEntity> memberships,
                                                              List<VolunteerApplicationEntity> applications) {
        Set<Long> organizationIds = Stream.concat(
                        memberships.stream().map(VolunteerEntity::getOrganizationId),
                        applications.stream().map(VolunteerApplicationEntity::getOrganizationId))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(organizationIds)) {
            return Collections.emptyMap();
        }
        return organizationService.lambdaQuery()
                .in(OrganizationEntity::getId, organizationIds)
                .list()
                .stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));
    }

    /**
     * 转换成员关系实体为响应对象
     */
    private AppVolunteerCenterResp.Membership toMembership(VolunteerEntity entity,
                                                           Map<Long, OrganizationEntity> organizationMap) {
        AppVolunteerCenterResp.Membership resp = new AppVolunteerCenterResp.Membership();
        resp.setId(entity.getId());
        resp.setOrganizationId(entity.getOrganizationId());
        resp.setOrganizationName(organizationName(entity.getOrganizationId(), organizationMap));
        resp.setRoleName(entity.getRoleName());
        resp.setStatus(entity.getStatus());
        resp.setStatusText(Objects.equals(entity.getStatus(), VOLUNTEER_STATUS_ACTIVE) ? "服务中" : "已退出");
        resp.setTotalHours(entity.getTotalHours());
        resp.setJoinedAt(entity.getJoinedAt());
        return resp;
    }

    /**
     * 转换申请记录实体为响应对象
     */
    private AppVolunteerCenterResp.Application toApplication(VolunteerApplicationEntity entity,
                                                             Map<Long, OrganizationEntity> organizationMap) {
        AppVolunteerCenterResp.Application resp = new AppVolunteerCenterResp.Application();
        resp.setId(entity.getId());
        resp.setOrganizationId(entity.getOrganizationId());
        resp.setOrganizationName(organizationName(entity.getOrganizationId(), organizationMap));
        resp.setReason(entity.getReason());
        resp.setStatus(entity.getStatus());
        resp.setStatusText(applicationStatusText(entity.getStatus()));
        resp.setApplyAt(entity.getApplyAt());
        resp.setUpdatedAt(entity.getUpdatedAt());
        return resp;
    }

    /**
     * 获取机构名称
     * <p>
     * 从机构映射表中获取机构名称，如果未找到则返回默认名称。
     * </p>
     */
    private String organizationName(Long organizationId, Map<Long, OrganizationEntity> organizationMap) {
        OrganizationEntity organization = organizationMap.get(organizationId);
        return organization == null ? "救助机构" : organization.getName();
    }

    /**
     * 转换机构实体为响应对象
     * <p>
     * 组装机构基础信息，并根据用户的成员关系和申请状态标记是否可申请。
     * </p>
     */
    private AppVolunteerOrganizationResp toOrganizationOption(OrganizationEntity organization,
                                                              VolunteerEntity membership,
                                                              VolunteerApplicationEntity application,
                                                              AppVolunteerOrganizationQueryReq req) {
        AppVolunteerOrganizationResp resp = new AppVolunteerOrganizationResp();
        resp.setId(organization.getId());
        resp.setName(organization.getName());
        resp.setType(organization.getType());
        resp.setCity(organization.getCity());
        resp.setAddress(organization.getAddress());
        resp.setLatitude(organization.getLatitude());
        resp.setLongitude(organization.getLongitude());
        resp.setDistanceKm(distanceKm(req, organization));
        resp.setIntroduction(organization.getIntroduction());
        if (membership != null) {
            resp.setMembershipStatus(membership.getStatus());
        }
        if (application != null) {
            resp.setApplicationStatus(application.getStatus());
            resp.setApplicationStatusText(applicationStatusText(application.getStatus()));
        }
        boolean hasActiveMembership = membership != null && Objects.equals(membership.getStatus(), VOLUNTEER_STATUS_ACTIVE);
        boolean hasBlockingApplication = application != null
                && (Objects.equals(application.getStatus(), APPLICATION_STATUS_PENDING)
                || Objects.equals(application.getStatus(), APPLICATION_STATUS_APPROVED));
        resp.setCanApply(!hasActiveMembership && !hasBlockingApplication);
        return resp;
    }

    private BigDecimal distanceKm(AppVolunteerOrganizationQueryReq req, OrganizationEntity organization) {
        if (req == null) {
            return null;
        }
        return GeoDistanceUtil.distanceKm(req.getLatitude(), req.getLongitude(),
                organization.getLatitude(), organization.getLongitude());
    }

    private Comparator<AppVolunteerOrganizationResp> organizationOptionComparator(AppVolunteerOrganizationQueryReq req) {
        return Comparator
                .comparing((AppVolunteerOrganizationResp item) -> Boolean.TRUE.equals(item.getCanApply())).reversed()
                // 城市是用户明确选择的筛选语义，应优先于距离兜底排序。
                .thenComparing((AppVolunteerOrganizationResp item) -> sameCity(item, req) ? 0 : 1)
                .thenComparing(item -> item.getDistanceKm() == null)
                .thenComparing(item -> item.getDistanceKm() == null ? BigDecimal.ZERO : item.getDistanceKm())
                .thenComparing(AppVolunteerOrganizationResp::getName, Comparator.nullsLast(String::compareTo));
    }

    private boolean sameCity(AppVolunteerOrganizationResp item, AppVolunteerOrganizationQueryReq req) {
        if (req == null || req.getCity() == null || item.getCity() == null) {
            return false;
        }
        return normalizeCity(item.getCity()).equals(normalizeCity(req.getCity()));
    }

    private String normalizeCity(String value) {
        return value == null ? "" : value.replace("市", "").replace("地区", "").trim().toLowerCase();
    }

    /**
     * 校验当前用户是否可以管理指定机构。
     */
    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(VolunteerErrorCodeConstants.VOLUNTEER_ORGANIZATION_FORBIDDEN);
        }
    }

    private Map<Long, UserEntity> loadUserMapFromApplications(List<VolunteerApplicationEntity> applications) {
        List<Long> userIds = applications.stream()
                .map(VolunteerApplicationEntity::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return loadUserMap(userIds);
    }

    private Map<Long, UserEntity> loadUserMapFromMembers(List<VolunteerEntity> members) {
        List<Long> userIds = members.stream()
                .map(VolunteerEntity::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return loadUserMap(userIds);
    }

    private Map<Long, UserEntity> loadUserMap(List<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(
                        com.baomidou.mybatisplus.core.toolkit.Wrappers.<UserEntity>lambdaQuery()
                                .in(UserEntity::getId, userIds))
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, UserProfileEntity> loadProfileMap(Set<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userProfileMapper.selectList(
                        com.baomidou.mybatisplus.core.toolkit.Wrappers.<UserProfileEntity>lambdaQuery()
                                .in(UserProfileEntity::getUserId, userIds))
                .stream()
                .collect(Collectors.toMap(UserProfileEntity::getUserId, Function.identity(), (left, right) -> left));
    }

    private OrgVolunteerApplicationResp toOrgApplicationResp(VolunteerApplicationEntity entity,
                                                             Map<Long, UserEntity> userMap,
                                                             Map<Long, UserProfileEntity> profileMap) {
        UserEntity user = userMap.get(entity.getUserId());
        UserProfileEntity profile = profileMap.get(entity.getUserId());
        OrgVolunteerApplicationResp resp = new OrgVolunteerApplicationResp();
        resp.setId(entity.getId());
        resp.setUserId(entity.getUserId());
        fillUserInfo(resp, user, profile);
        resp.setOrganizationId(entity.getOrganizationId());
        resp.setReason(entity.getReason());
        resp.setStatus(entity.getStatus());
        resp.setStatusText(applicationStatusText(entity.getStatus()));
        resp.setApplyAt(entity.getApplyAt());
        resp.setUpdatedAt(entity.getUpdatedAt());
        return resp;
    }

    private OrgVolunteerResp toOrgVolunteerResp(VolunteerEntity entity,
                                                Map<Long, UserEntity> userMap,
                                                Map<Long, UserProfileEntity> profileMap) {
        UserEntity user = userMap.get(entity.getUserId());
        UserProfileEntity profile = profileMap.get(entity.getUserId());
        OrgVolunteerResp resp = new OrgVolunteerResp();
        resp.setId(entity.getId());
        resp.setUserId(entity.getUserId());
        fillUserInfo(resp, user, profile);
        resp.setOrganizationId(entity.getOrganizationId());
        resp.setRoleName(entity.getRoleName());
        resp.setStatus(entity.getStatus());
        resp.setStatusText(volunteerStatusText(entity.getStatus()));
        resp.setTotalHours(entity.getTotalHours());
        resp.setJoinedAt(entity.getJoinedAt());
        return resp;
    }

    private void fillUserInfo(OrgVolunteerApplicationResp resp, UserEntity user, UserProfileEntity profile) {
        if (user != null) {
            resp.setUsername(user.getUsername());
            resp.setPhone(user.getPhone());
            resp.setEmail(user.getEmail());
        }
        if (profile != null) {
            resp.setRealName(profile.getRealName());
            resp.setCity(profile.getCity());
            resp.setOccupation(profile.getOccupation());
        }
    }

    private void fillUserInfo(OrgVolunteerResp resp, UserEntity user, UserProfileEntity profile) {
        if (user != null) {
            resp.setUsername(user.getUsername());
            resp.setPhone(user.getPhone());
            resp.setEmail(user.getEmail());
        }
        if (profile != null) {
            resp.setRealName(profile.getRealName());
            resp.setCity(profile.getCity());
            resp.setOccupation(profile.getOccupation());
        }
    }

    private boolean matchesKeyword(OrgVolunteerApplicationResp item, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String value = keyword.trim().toLowerCase();
        return contains(value, item.getUsername(), item.getRealName(), item.getPhone(),
                item.getEmail(), item.getCity(), item.getOccupation(), item.getReason());
    }

    private boolean matchesKeyword(OrgVolunteerResp item, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String value = keyword.trim().toLowerCase();
        return contains(value, item.getUsername(), item.getRealName(), item.getPhone(),
                item.getEmail(), item.getCity(), item.getOccupation(), item.getRoleName());
    }

    private boolean contains(String keyword, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase().contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private <T> IPage<T> toPage(List<T> records, Long pageNo, Long pageSize) {
        long current = pageNo == null || pageNo <= 0 ? 1 : pageNo;
        long size = pageSize == null || pageSize <= 0 ? 10 : pageSize;
        long from = Math.min((current - 1) * size, records.size());
        long to = Math.min(from + size, records.size());
        Page<T> page = Page.of(current, size, records.size());
        page.setRecords(records.subList((int) from, (int) to));
        return page;
    }

    private String volunteerStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "服务中";
            case 1 -> "已退出";
            default -> "未知";
        };
    }

    /**
     * 获取申请状态文本描述
     */
    private String applicationStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "未通过";
            default -> "未知";
        };
    }
}
