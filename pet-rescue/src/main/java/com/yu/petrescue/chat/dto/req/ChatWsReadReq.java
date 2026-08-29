package com.yu.petrescue.chat.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * WebSocket标记已读请求。
 */
@Data
public class ChatWsReadReq {

    @NotNull(message = "sessionId不能为空")
    @Positive(message = "sessionId必须大于0")
    private Long sessionId;

    /**
     * 阅读身份: user/org_admin。当前只用于保留客户端身份语义。
     */
    private String senderType = "user";
}
