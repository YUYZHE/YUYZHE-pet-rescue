package com.yu.petrescue.chat.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端聊天会话摘要。
 */
@Data
public class OrgChatSessionResp {

    private Long sessionId;

    private Long userId;

    private String userName;

    private String userAvatar;

    private Long applicationId;

    private Long animalId;

    private String animalName;

    private String animalCoverUrl;

    private Long organizationId;

    private String organizationName;

    private String lastMessagePreview;

    private LocalDateTime lastMessageAt;

    private Long unreadCount;

    private Integer status;

    private LocalDateTime createdAt;
}
