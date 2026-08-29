package com.yu.petrescue.chat.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.chat.dto.req.OrgChatConsultationCreateReq;
import com.yu.petrescue.chat.dto.req.OrgChatMessagePageReq;
import com.yu.petrescue.chat.dto.req.OrgChatMessageSendReq;
import com.yu.petrescue.chat.dto.req.OrgChatSessionPageReq;
import com.yu.petrescue.chat.dto.resp.OrgChatMessageResp;
import com.yu.petrescue.chat.dto.resp.OrgChatSessionResp;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端咨询会话接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/chats")
public class OrgAdminChatController {

    private final ChatService chatService;

    @PostMapping("/consultations")
    public ApiResponse<OrgChatSessionResp> createConsultation(@Valid @RequestBody OrgChatConsultationCreateReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.orgCreateOrGetConsultation(operatorId, req));
    }

    @GetMapping("/sessions/page")
    public ApiResponse<IPage<OrgChatSessionResp>> pageSessions(@Valid OrgChatSessionPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.orgPageSessions(operatorId, req));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<OrgChatSessionResp> detail(@PathVariable @NotNull @Positive Long sessionId,
                                                  @RequestParam @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.orgDetail(operatorId, sessionId, organizationId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<IPage<OrgChatMessageResp>> pageMessages(@PathVariable @NotNull @Positive Long sessionId,
                                                               @Valid OrgChatMessagePageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.orgPageMessages(operatorId, sessionId, req));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ApiResponse<OrgChatMessageResp> sendMessage(@PathVariable @NotNull @Positive Long sessionId,
                                                       @Valid @RequestBody OrgChatMessageSendReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(chatService.orgSendMessage(operatorId, sessionId, req));
    }

    @PostMapping("/sessions/{sessionId}/read")
    public ApiResponse<Void> markRead(@PathVariable @NotNull @Positive Long sessionId,
                                      @RequestParam @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        chatService.orgMarkRead(operatorId, sessionId, organizationId);
        return ApiResponse.success(null);
    }

    @PutMapping("/sessions/{sessionId}/close")
    public ApiResponse<Void> closeSession(@PathVariable @NotNull @Positive Long sessionId,
                                          @RequestParam @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        chatService.orgCloseSession(operatorId, sessionId, organizationId);
        return ApiResponse.success(null);
    }
}
