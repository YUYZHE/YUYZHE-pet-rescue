package com.yu.petrescue.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.mapper.RoleMapper;
import com.yu.petrescue.user.service.RoleService;
import org.springframework.stereotype.Service;

/**
 * Role 服务实现。
 */
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, RoleEntity> implements RoleService {
}