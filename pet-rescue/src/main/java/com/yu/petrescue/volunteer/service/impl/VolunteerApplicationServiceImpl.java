package com.yu.petrescue.volunteer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.mapper.RoleMapper;
import com.yu.petrescue.user.mapper.UserRoleMapper;
import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerApplicationMapper;
import com.yu.petrescue.volunteer.mapper.VolunteerMapper;
import com.yu.petrescue.volunteer.service.VolunteerApplicationService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.yu.petrescue.user.constant.RoleConstants.VOLUNTEER;

/**
 * 志愿者申请服务实现。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VolunteerApplicationServiceImpl
        extends ServiceImpl<VolunteerApplicationMapper, VolunteerApplicationEntity>
        implements VolunteerApplicationService {

    private static final Integer APPLICATION_STATUS_APPROVED = 1;
    private static final Integer VOLUNTEER_STATUS_ACTIVE = 0;
    private static final String DEFAULT_ROLE_NAME = "机构志愿者";

    private final VolunteerMapper volunteerMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(VolunteerApplicationEntity entity) {
        boolean saved = super.save(entity);
        if (saved) {
            syncVolunteerMembershipIfApproved(entity);
        }
        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(VolunteerApplicationEntity entity) {
        boolean updated = super.updateById(entity);
        if (updated && APPLICATION_STATUS_APPROVED.equals(entity.getStatus())) {
            VolunteerApplicationEntity latest = getById(entity.getId());
            syncVolunteerMembershipIfApproved(latest);
        }
        return updated;
    }

    /**
     * 审核通过后自动创建或激活志愿者成员，避免申请服务反向依赖志愿者服务形成循环依赖。
     */
    private void syncVolunteerMembershipIfApproved(VolunteerApplicationEntity application) {
        if (application == null || !APPLICATION_STATUS_APPROVED.equals(application.getStatus())) {
            return;
        }
        VolunteerEntity existing = volunteerMapper.selectOne(new LambdaQueryWrapper<VolunteerEntity>()
                .eq(VolunteerEntity::getUserId, application.getUserId())
                .eq(VolunteerEntity::getOrganizationId, application.getOrganizationId())
                .last("LIMIT 1"));
        if (existing == null) {
            VolunteerEntity volunteer = new VolunteerEntity();
            volunteer.setUserId(application.getUserId());
            volunteer.setOrganizationId(application.getOrganizationId());
            volunteer.setRoleName(DEFAULT_ROLE_NAME);
            volunteer.setStatus(VOLUNTEER_STATUS_ACTIVE);
            volunteer.setTotalHours(0);
            volunteer.setJoinedAt(LocalDateTime.now());
            volunteerMapper.insert(volunteer);
            assignVolunteerRole(application.getUserId());
            return;
        }
        if (!VOLUNTEER_STATUS_ACTIVE.equals(existing.getStatus())) {
            existing.setStatus(VOLUNTEER_STATUS_ACTIVE);
            existing.setJoinedAt(LocalDateTime.now());
            volunteerMapper.updateById(existing);
        }
        assignVolunteerRole(application.getUserId());
    }

    /**
     * 审核通过后同步 RBAC 角色，让用户端/权限侧能识别志愿者身份。
     */
    private void assignVolunteerRole(Long userId) {
        RoleEntity role = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                .eq(RoleEntity::getCode, VOLUNTEER)
                .last("LIMIT 1"));
        if (role == null) {
            log.warn("志愿者角色未配置，无法同步用户角色，userId={}", userId);
            return;
        }
        Long count = userRoleMapper.selectCount(Wrappers.<UserRoleEntity>lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId)
                .eq(UserRoleEntity::getRoleId, role.getId()));
        if (count != null && count > 0) {
            return;
        }
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(userId);
        userRole.setRoleId(role.getId());
        userRole.setAssignedAt(LocalDateTime.now());
        userRoleMapper.insert(userRole);
    }
}
