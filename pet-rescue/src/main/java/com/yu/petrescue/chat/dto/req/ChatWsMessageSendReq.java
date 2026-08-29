package com.yu.petrescue.chat.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * WebSocket发送聊天消息请求。
 */
@Data
public class ChatWsMessageSendReq {

    @NotNull(message = "sessionId不能为空")
    @Positive(message = "sessionId必须大于0")
    private Long sessionId;

    private String contentType = "text";

    /**
     * 发送身份: user/org_admin。旧客户端不传时按普通用户处理。
     */
    private String senderType = "user";

    @Size(max = 500, message = "消息内容不能超过500字")
    private String content;

    @Size(max = 500, message = "附件对象名不能超过500字")
    private String attachmentObjectName;

    @Size(max = 255, message = "附件名称不能超过255字")
    private String attachmentName;

    private Long attachmentSize;

    @Size(max = 120, message = "附件MIME类型不能超过120字")
    private String attachmentMimeType;
}
