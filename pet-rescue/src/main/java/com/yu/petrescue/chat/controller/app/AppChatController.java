package com.yu.petrescue.chat.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.chat.dto.req.AppChatConsultationCreateReq;
import com.yu.petrescue.chat.dto.req.AppChatMessagePageReq;
import com.yu.petrescue.chat.dto.req.AppChatMessageSendReq;
import com.yu.petrescue.chat.dto.req.AppChatSessionPageReq;
import com.yu.petrescue.chat.dto.resp.AppChatMessageResp;
import com.yu.petrescue.chat.dto.resp.AppChatSessionDetailResp;
import com.yu.petrescue.chat.dto.resp.AppChatSessionResp;
import com.yu.petrescue.chat.service.ChatService;
import com.yu.petrescue.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端聊天与咨询接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/user/chats")
public class AppChatController {

    private final ChatService chatService;

    @PostMapping("/consultations")
    public ApiResponse<AppChatSessionResp> createConsultation(@Valid @RequestBody AppChatConsultationCreateReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.createOrGetConsultation(userId, req));
    }

    @GetMapping("/sessions/page")
    public ApiResponse<IPage<AppChatSessionResp>> pageSessions(@Valid AppChatSessionPageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.pageSessions(userId, req));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<AppChatSessionDetailResp> detail(@PathVariable @NotNull @Positive Long sessionId) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.detail(userId, sessionId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<IPage<AppChatMessageResp>> pageMessages(@PathVariable @NotNull @Positive Long sessionId,
                                                               @Valid AppChatMessagePageReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.pageMessages(userId, sessionId, req));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ApiResponse<AppChatMessageResp> sendMessage(@PathVariable @NotNull @Positive Long sessionId,
                                                       @Valid @RequestBody AppChatMessageSendReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.sendMessage(userId, sessionId, req));
    }

    @PostMapping("/sessions/{sessionId}/read")
    public ApiResponse<Void> markRead(@PathVariable @NotNull @Positive Long sessionId) {
        Long userId = StpUtil.getLoginIdAsLong();
        chatService.markRead(userId, sessionId);
        return ApiResponse.success(null);
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount() {
        Long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.unreadCount(userId));
    }
}
