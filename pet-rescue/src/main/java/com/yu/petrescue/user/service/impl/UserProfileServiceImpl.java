package com.yu.petrescue.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.mapper.UserProfileMapper;
import com.yu.petrescue.user.service.UserProfileService;
import org.springframework.stereotype.Service;

/**
 * UserProfile 服务实现。
 */
@Service
public class UserProfileServiceImpl extends ServiceImpl<UserProfileMapper, UserProfileEntity> implements UserProfileService {
}