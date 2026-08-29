package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.chat.entity.ChatMessageReadEntity;
import com.yu.petrescue.chat.mapper.ChatMessageReadMapper;
import com.yu.petrescue.chat.service.ChatMessageReadService;
import org.springframework.stereotype.Service;

/**
 * ChatMessageRead 服务实现。
 */
@Service
public class ChatMessageReadServiceImpl extends ServiceImpl<ChatMessageReadMapper, ChatMessageReadEntity> implements ChatMessageReadService {
}