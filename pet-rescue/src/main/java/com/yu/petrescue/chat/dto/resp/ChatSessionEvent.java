package com.yu.petrescue.chat.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实时会话摘要变更事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatSessionEvent {

    private Long sessionId;

    private Object session;
}
