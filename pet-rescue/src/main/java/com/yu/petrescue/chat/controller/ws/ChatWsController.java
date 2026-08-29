package com.yu.petrescue.chat.controller.ws;

import com.yu.petrescue.chat.dto.req.AppChatMessageSendReq;
import com.yu.petrescue.chat.dto.req.ChatWsMessageSendReq;
import com.yu.petrescue.chat.dto.req.ChatWsReadReq;
import com.yu.petrescue.chat.service.ChatService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

import static com.yu.petrescue.chat.enums.ChatErrorCodeConstants.CHAT_WEBSOCKET_UNAUTHORIZED;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * WebSocket聊天消息入口。
 */
@Controller
@Validated
@RequiredArgsConstructor
public class ChatWsController {

    private final ChatService chatService;

    @MessageMapping("/chat.send")
    public void sendMessage(@Valid ChatWsMessageSendReq req, Principal principal) {
        if ("org_admin".equals(req.getSenderType())) {
            sendOrgMessage(req, principal);
            return;
        }
        sendAppMessage(req, principal);
    }

    @MessageMapping("/chat/app/send")
    public void sendAppMessageByPath(@Valid ChatWsMessageSendReq req, Principal principal) {
        sendAppMessage(req, principal);
    }

    @MessageMapping("/chat.app.send")
    public void sendAppMessage(@Valid ChatWsMessageSendReq req, Principal principal) {
        Long userId = currentUserId(principal);
        AppChatMessageSendReq sendReq = new AppChatMessageSendReq();
        sendReq.setContentType(req.getContentType());
        sendReq.setContent(req.getContent());
        sendReq.setAttachmentObjectName(req.getAttachmentObjectName());
        sendReq.setAttachmentName(req.getAttachmentName());
        sendReq.setAttachmentSize(req.getAttachmentSize());
        sendReq.setAttachmentMimeType(req.getAttachmentMimeType());
        chatService.sendRealtimeMessage(userId, req.getSessionId(), sendReq);
    }

    @MessageMapping("/chat/org/send")
    public void sendOrgMessageByPath(@Valid ChatWsMessageSendReq req, Principal principal) {
        sendOrgMessage(req, principal);
    }

    @MessageMapping("/chat.org.send")
    public void sendOrgMessage(@Valid ChatWsMessageSendReq req, Principal principal) {
        Long userId = currentUserId(principal);
        AppChatMessageSendReq sendReq = new AppChatMessageSendReq();
        sendReq.setContentType(req.getContentType());
        sendReq.setContent(req.getContent());
        sendReq.setAttachmentObjectName(req.getAttachmentObjectName());
        sendReq.setAttachmentName(req.getAttachmentName());
        sendReq.setAttachmentSize(req.getAttachmentSize());
        sendReq.setAttachmentMimeType(req.getAttachmentMimeType());
        chatService.sendRealtimeOrgMessage(userId, req.getSessionId(), sendReq);
    }

    @MessageMapping("/chat.read")
    public void markRead(@Valid ChatWsReadReq req, Principal principal) {
        markAppRead(req, principal);
    }

    @MessageMapping("/chat/app/read")
    public void markAppReadByPath(@Valid ChatWsReadReq req, Principal principal) {
        markAppRead(req, principal);
    }

    @MessageMapping("/chat.app.read")
    public void markAppRead(@Valid ChatWsReadReq req, Principal principal) {
        Long userId = currentUserId(principal);
        chatService.markRealtimeRead(userId, req.getSessionId());
    }

    @MessageMapping("/chat/org/read")
    public void markOrgReadByPath(@Valid ChatWsReadReq req, Principal principal) {
        markOrgRead(req, principal);
    }

    @MessageMapping("/chat.org.read")
    public void markOrgRead(@Valid ChatWsReadReq req, Principal principal) {
        Long userId = currentUserId(principal);
        chatService.markRealtimeRead(userId, req.getSessionId());
    }

    private Long currentUserId(Principal principal) {
        if (principal == null) {
            throw exception(CHAT_WEBSOCKET_UNAUTHORIZED);
        }
        return Long.valueOf(principal.getName());
    }
}
