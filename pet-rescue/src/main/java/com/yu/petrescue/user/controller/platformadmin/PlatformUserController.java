package com.yu.petrescue.user.controller.platformadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.user.dto.req.PlatformUserPageReq;
import com.yu.petrescue.user.dto.req.PlatformUserRoleReq;
import com.yu.petrescue.user.dto.req.PlatformUserStatusReq;
import com.yu.petrescue.user.dto.resp.PlatformUserResp;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.service.RoleService;
import com.yu.petrescue.user.service.UserProfileService;
import com.yu.petrescue.user.service.UserRoleService;
import com.yu.petrescue.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static com.yu.petrescue.user.constant.AuthConstants.USER_STATUS_ACTIVE;

/**
 * 平台端用户管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/platform-admin/users")
public class PlatformUserController {

    private final UserService userService;
    private final UserProfileService userProfileService;
    private final RoleService roleService;
    private final UserRoleService userRoleService;

    /**
     * 分页查询用户。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<PlatformUserResp>> page(@Valid @RequestBody PlatformUserPageReq req) {
        List<Long> roleUserIds = loadRoleUserIds(req.getRoleCode());
        if (StringUtils.hasText(req.getRoleCode()) && roleUserIds.isEmpty()) {
            Page<PlatformUserResp> empty = Page.of(req.getPageNo(), req.getPageSize(), 0);
            empty.setRecords(Collections.emptyList());
            return ApiResponse.success(empty);
        }

        Page<UserEntity> page = userService.lambdaQuery()
                .eq(req.getStatus() != null, UserEntity::getStatus, req.getStatus())
                .in(!roleUserIds.isEmpty(), UserEntity::getId, roleUserIds)
                .and(StringUtils.hasText(req.getKeyword()), wrapper -> wrapper
                        .like(UserEntity::getUsername, req.getKeyword().trim())
                        .or()
                        .like(UserEntity::getPhone, req.getKeyword().trim())
                        .or()
                        .like(UserEntity::getEmail, req.getKeyword().trim()))
                .orderByDesc(UserEntity::getCreatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<PlatformUserResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toRespList(page.getRecords()));
        return ApiResponse.success(result);
    }

    /**
     * 查询用户详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<PlatformUserResp> detail(@PathVariable("id") @NotNull @Positive Long id) {
        UserEntity user = userService.getById(id);
        if (user == null) {
            throw exception(NOT_FOUND);
        }
        return ApiResponse.success(toResp(user, loadProfileMap(List.of(user)).get(user.getId()),
                loadRoleMap(List.of(user)).getOrDefault(user.getId(), Collections.emptyList())));
    }

    /**
     * 更新用户状态。
     */
    @PutMapping("/{id}/status")
    public ApiResponse<PlatformUserResp> updateStatus(@PathVariable("id") @NotNull @Positive Long id,
                                                      @Valid @RequestBody PlatformUserStatusReq req) {
        UserEntity user = userService.getById(id);
        if (user == null) {
            throw exception(NOT_FOUND);
        }
        user.setStatus(req.getStatus());
        user.setUpdatedAt(LocalDateTime.now());
        userService.updateById(user);
        if (!Integer.valueOf(USER_STATUS_ACTIVE).equals(req.getStatus())) {
            StpUtil.logout(id);
        }
        return detail(id);
    }

    /**
     * 更新用户角色。
     */
    @PutMapping("/{id}/roles")
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<PlatformUserResp> updateRoles(@PathVariable("id") @NotNull @Positive Long id,
                                                     @Valid @RequestBody PlatformUserRoleReq req) {
        if (userService.getById(id) == null) {
            throw exception(NOT_FOUND);
        }
        List<String> roleCodes = req.getRoleCodes().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        List<RoleEntity> roles = roleCodes.isEmpty()
                ? Collections.emptyList()
                : roleService.lambdaQuery().in(RoleEntity::getCode, roleCodes).list();
        if (roles.size() != roleCodes.size()) {
            throw invalidParamException("角色编码不存在");
        }

        userRoleService.lambdaUpdate()
                .eq(UserRoleEntity::getUserId, id)
                .remove();
        if (!roles.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            userRoleService.saveBatch(roles.stream().map(role -> {
                UserRoleEntity userRole = new UserRoleEntity();
                userRole.setUserId(id);
                userRole.setRoleId(role.getId());
                userRole.setAssignedAt(now);
                return userRole;
            }).toList());
        }
        return detail(id);
    }

    private List<Long> loadRoleUserIds(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return Collections.emptyList();
        }
        RoleEntity role = roleService.lambdaQuery()
                .eq(RoleEntity::getCode, roleCode.trim())
                .one();
        if (role == null) {
            return Collections.emptyList();
        }
        return userRoleService.lambdaQuery()
                .eq(UserRoleEntity::getRoleId, role.getId())
                .list()
                .stream()
                .map(UserRoleEntity::getUserId)
                .distinct()
                .toList();
    }

    private List<PlatformUserResp> toRespList(List<UserEntity> users) {
        if (CollectionUtils.isEmpty(users)) {
            return Collections.emptyList();
        }
        Map<Long, UserProfileEntity> profileMap = loadProfileMap(users);
        Map<Long, List<RoleEntity>> roleMap = loadRoleMap(users);
        return users.stream()
                .map(user -> toResp(user, profileMap.get(user.getId()),
                        roleMap.getOrDefault(user.getId(), Collections.emptyList())))
                .toList();
    }

    private Map<Long, UserProfileEntity> loadProfileMap(List<UserEntity> users) {
        Set<Long> userIds = users.stream().map(UserEntity::getId).collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userProfileService.lambdaQuery()
                .in(UserProfileEntity::getUserId, userIds)
                .list()
                .stream()
                .collect(Collectors.toMap(UserProfileEntity::getUserId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, List<RoleEntity>> loadRoleMap(List<UserEntity> users) {
        Set<Long> userIds = users.stream().map(UserEntity::getId).collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        List<UserRoleEntity> userRoles = userRoleService.lambdaQuery()
                .in(UserRoleEntity::getUserId, userIds)
                .list();
        if (CollectionUtils.isEmpty(userRoles)) {
            return Collections.emptyMap();
        }
        Map<Long, RoleEntity> roles = roleService.lambdaQuery()
                .in(RoleEntity::getId, userRoles.stream().map(UserRoleEntity::getRoleId).collect(Collectors.toSet()))
                .list()
                .stream()
                .collect(Collectors.toMap(RoleEntity::getId, Function.identity()));
        return userRoles.stream()
                .filter(userRole -> roles.containsKey(userRole.getRoleId()))
                .collect(Collectors.groupingBy(UserRoleEntity::getUserId,
                        Collectors.mapping(userRole -> roles.get(userRole.getRoleId()), Collectors.toList())));
    }

    private PlatformUserResp toResp(UserEntity user, UserProfileEntity profile, List<RoleEntity> roles) {
        PlatformUserResp resp = new PlatformUserResp();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setPhone(user.getPhone());
        resp.setEmail(user.getEmail());
        resp.setRealName(profile == null ? null : profile.getRealName());
        resp.setAvatar(profile == null ? null : profile.getAvatar());
        resp.setStatus(user.getStatus());
        resp.setStatusText(statusText(user.getStatus()));
        resp.setRegisteredFrom(user.getRegisteredFrom());
        resp.setLastLoginAt(user.getLastLoginAt());
        resp.setCreatedAt(user.getCreatedAt());
        resp.setRoleCodes(roles.stream().map(RoleEntity::getCode).toList());
        resp.setRoleNames(roles.stream().map(RoleEntity::getName).toList());
        return resp;
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "禁用";
            case 1 -> "正常";
            case 2 -> "锁定";
            default -> "未知";
        };
    }
}
