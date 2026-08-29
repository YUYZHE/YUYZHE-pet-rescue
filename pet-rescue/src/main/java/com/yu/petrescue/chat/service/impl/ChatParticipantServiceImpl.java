package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.chat.entity.ChatParticipantEntity;
import com.yu.petrescue.chat.mapper.ChatParticipantMapper;
import com.yu.petrescue.chat.service.ChatParticipantService;
import org.springframework.stereotype.Service;

/**
 * ChatParticipant 服务实现。
 */
@Service
public class ChatParticipantServiceImpl extends ServiceImpl<ChatParticipantMapper, ChatParticipantEntity> implements ChatParticipantService {
}