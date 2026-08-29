package com.yu.petrescue.chat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.chat.dto.req.AppChatConsultationCreateReq;
import com.yu.petrescue.chat.dto.req.AppChatMessagePageReq;
import com.yu.petrescue.chat.dto.req.AppChatMessageSendReq;
import com.yu.petrescue.chat.dto.req.AppChatSessionPageReq;
import com.yu.petrescue.chat.dto.req.OrgChatConsultationCreateReq;
import com.yu.petrescue.chat.dto.req.OrgChatMessagePageReq;
import com.yu.petrescue.chat.dto.req.OrgChatMessageSendReq;
import com.yu.petrescue.chat.dto.req.OrgChatSessionPageReq;
import com.yu.petrescue.chat.dto.resp.AppChatMessageResp;
import com.yu.petrescue.chat.dto.resp.AppChatSessionDetailResp;
import com.yu.petrescue.chat.dto.resp.AppChatSessionResp;
import com.yu.petrescue.chat.dto.resp.OrgChatMessageResp;
import com.yu.petrescue.chat.dto.resp.OrgChatSessionResp;

/**
 * 聊天业务服务接口。
 */
public interface ChatService {

    AppChatSessionResp createOrGetConsultation(Long userId, AppChatConsultationCreateReq req);

    IPage<AppChatSessionResp> pageSessions(Long userId, AppChatSessionPageReq req);

    AppChatSessionDetailResp detail(Long userId, Long sessionId);

    IPage<AppChatMessageResp> pageMessages(Long userId, Long sessionId, AppChatMessagePageReq req);

    AppChatMessageResp sendMessage(Long userId, Long sessionId, AppChatMessageSendReq req);

    void markRead(Long userId, Long sessionId);

    Long unreadCount(Long userId);

    OrgChatSessionResp orgCreateOrGetConsultation(Long operatorId, OrgChatConsultationCreateReq req);

    IPage<OrgChatSessionResp> orgPageSessions(Long operatorId, OrgChatSessionPageReq req);

    OrgChatSessionResp orgDetail(Long operatorId, Long sessionId, Long organizationId);

    IPage<OrgChatMessageResp> orgPageMessages(Long operatorId, Long sessionId, OrgChatMessagePageReq req);

    OrgChatMessageResp orgSendMessage(Long operatorId, Long sessionId, OrgChatMessageSendReq req);

    void orgMarkRead(Long operatorId, Long sessionId, Long organizationId);

    void orgCloseSession(Long operatorId, Long sessionId, Long organizationId);

    AppChatMessageResp sendRealtimeMessage(Long userId, Long sessionId, AppChatMessageSendReq req);

    OrgChatMessageResp sendRealtimeOrgMessage(Long operatorId, Long sessionId, AppChatMessageSendReq req);

    void markRealtimeRead(Long userId, Long sessionId);
}
