package com.yu.petrescue.chat.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * App端聊天会话摘要。
 */
@Data
public class AppChatSessionResp {

    private Long sessionId;

    private String businessType;

    private String sessionName;

    private Long animalId;

    private String animalName;

    private String animalCoverUrl;

    private Long organizationId;

    private String organizationName;

    private String peerName;

    private String lastMessagePreview;

    private LocalDateTime lastMessageAt;

    private Long unreadCount;
}
