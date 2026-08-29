package com.yu.petrescue.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.RolePermissionEntity;
import com.yu.petrescue.user.mapper.RolePermissionMapper;
import com.yu.petrescue.user.service.RolePermissionService;
import org.springframework.stereotype.Service;

/**
 * RolePermission 服务实现。
 */
@Service
public class RolePermissionServiceImpl extends ServiceImpl<RolePermissionMapper, RolePermissionEntity> implements RolePermissionService {
}