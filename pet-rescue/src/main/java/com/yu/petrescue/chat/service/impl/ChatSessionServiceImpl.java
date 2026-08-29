package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import com.yu.petrescue.chat.mapper.ChatSessionMapper;
import com.yu.petrescue.chat.service.ChatSessionService;
import org.springframework.stereotype.Service;

/**
 * ChatSession 服务实现。
 */
@Service
public class ChatSessionServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSessionEntity> implements ChatSessionService {
}