package com.yu.petrescue.chat.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * App端聊天消息响应。
 */
@Data
public class AppChatMessageResp {

    private Long id;

    private Long sessionId;

    private Long senderId;

    private String senderName;

    private String senderAvatar;

    private String senderType;

    private Boolean fromSelf;

    private String contentType;

    private String content;

    private String attachmentObjectName;

    private String attachmentUrl;

    private String attachmentName;

    private Long attachmentSize;

    private String attachmentMimeType;

    private LocalDateTime sendAt;
}
