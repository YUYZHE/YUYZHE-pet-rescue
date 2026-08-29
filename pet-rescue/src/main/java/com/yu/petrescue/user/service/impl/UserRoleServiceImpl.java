package com.yu.petrescue.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.mapper.UserRoleMapper;
import com.yu.petrescue.user.service.UserRoleService;
import org.springframework.stereotype.Service;

/**
 * UserRole 服务实现。
 */
@Service
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRoleEntity> implements UserRoleService {
}