package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.chat.entity.NotificationEntity;
import com.yu.petrescue.chat.mapper.NotificationMapper;
import com.yu.petrescue.chat.service.NotificationService;
import org.springframework.stereotype.Service;

/**
 * Notification 服务实现。
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, NotificationEntity> implements NotificationService {
}