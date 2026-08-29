package com.yu.petrescue.chat.dto.resp;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实时已读事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatReadEvent {

    private Long sessionId;

    private Long readerId;

    private LocalDateTime readAt;
}
