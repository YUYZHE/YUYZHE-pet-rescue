package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.chat.entity.ChatMessageEntity;
import com.yu.petrescue.chat.mapper.ChatMessageMapper;
import com.yu.petrescue.chat.service.ChatMessageService;
import org.springframework.stereotype.Service;

/**
 * ChatMessage 服务实现。
 */
@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessageEntity> implements ChatMessageService {
}