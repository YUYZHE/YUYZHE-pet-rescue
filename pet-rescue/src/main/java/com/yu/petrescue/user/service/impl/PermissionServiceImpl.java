package com.yu.petrescue.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.PermissionEntity;
import com.yu.petrescue.user.mapper.PermissionMapper;
import com.yu.petrescue.user.service.PermissionService;
import org.springframework.stereotype.Service;

/**
 * Permission 服务实现。
 */
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, PermissionEntity> implements PermissionService {
}