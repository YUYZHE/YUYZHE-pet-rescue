package com.yu.petrescue.common.security.service;

import cn.dev33.satoken.stp.StpInterface;
import com.yu.petrescue.user.entity.PermissionEntity;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.RolePermissionEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.service.PermissionService;
import com.yu.petrescue.user.service.RolePermissionService;
import com.yu.petrescue.user.service.RoleService;
import com.yu.petrescue.user.service.UserRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final RolePermissionService rolePermissionService;
    private final PermissionService permissionService;
    private final UserRoleService userRoleService;
    private final RoleService roleService;

    /**
     * 返回一个账号所拥有的权限码集合
     * <p>
     * 逻辑流程：
     * 1. 根据用户ID查询用户-角色关联表，获取所有角色ID
     * 2. 对每个角色ID，查询角色-权限关联表，获取权限ID列表
     * 3. 去重权限ID后，查询权限表获取权限实体
     * 4. 过滤掉无效权限（null或code为空），返回权限码列表
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return userRoleService.lambdaQuery()
                .eq(loginId != null, UserRoleEntity::getUserId, loginId)  // 根据用户ID查询用户角色关联
                .list()  // 获取用户角色关联列表
                .stream()
                .map(UserRoleEntity::getRoleId)  // 提取角色ID
                .distinct()  // 去重角色ID
                .flatMap(roleId -> rolePermissionService.lambdaQuery()  // 对每个角色ID查询角色权限关联
                        .eq(RolePermissionEntity::getRoleId, roleId)
                        .list()
                        .stream()
                        .map(RolePermissionEntity::getPermissionId))  // 提取权限ID
                .distinct()  // 去重权限ID
                .map(permissionService::getById)  // 根据权限ID查询权限实体
                .filter(permission -> permission != null
                        && permission.getCode() != null && !permission.getCode().isEmpty())  // 过滤无效权限
                .map(PermissionEntity::getCode)  // 提取权限码
                .toList();  // 转换为列表
    }

    /**
     * 返回一个账号所拥有的角色标识集合（权限与角色可分开校验）
     * <p>
     * 逻辑流程：
     * 1. 根据用户ID查询用户-角色关联表，获取所有角色ID
     * 2. 对每个角色ID，查询角色表获取角色实体
     * 3. 过滤掉无效角色（null或code为空），返回角色码列表
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return userRoleService.lambdaQuery()
                .eq(loginId != null, UserRoleEntity::getUserId, loginId)  // 根据用户ID查询用户角色关联
                .list()  // 获取用户角色关联列表
                .stream()
                .map(UserRoleEntity::getRoleId)  // 提取角色ID
                .distinct()  // 去重角色ID
                .map(roleId -> {
                    RoleEntity role = roleService.getById(roleId);  // 根据角色ID查询角色实体
                    return role != null ? role.getCode() : null;  // 返回角色码或null
                })
                .filter(code -> code != null && !code.isEmpty())  // 过滤无效角色码
                .toList();  // 转换为列表
    }
}
