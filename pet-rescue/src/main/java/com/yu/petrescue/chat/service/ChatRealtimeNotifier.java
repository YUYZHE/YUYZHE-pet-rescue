package com.yu.petrescue.chat.service;

import com.yu.petrescue.chat.entity.ChatMessageEntity;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import java.time.LocalDateTime;

/**
 * 聊天实时推送服务。
 */
public interface ChatRealtimeNotifier {

    void notifyMessage(ChatSessionEntity session, ChatMessageEntity message);

    void notifySessionUpdated(ChatSessionEntity session);

    void notifyRead(Long sessionId, Long readerId, LocalDateTime readAt);
}
