package com.yu.petrescue.chat.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.chat.constant.ChatConstants;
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
import com.yu.petrescue.chat.entity.ChatMessageEntity;
import com.yu.petrescue.chat.entity.ChatParticipantEntity;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import com.yu.petrescue.chat.service.ChatMessageService;
import com.yu.petrescue.chat.service.ChatParticipantService;
import com.yu.petrescue.chat.service.ChatRealtimeNotifier;
import com.yu.petrescue.chat.service.ChatService;
import com.yu.petrescue.chat.service.ChatSessionService;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.service.UserProfileService;
import com.yu.petrescue.user.service.UserService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.chat.enums.ChatErrorCodeConstants.*;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 聊天业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final List<Integer> PUBLIC_VISIBLE_ANIMAL_STATUSES = List.of(1, 2, 3, 4);
    private static final int ORGANIZATION_STATUS_ACTIVE = 1;
    private static final String MEDIA_TYPE_IMAGE = "image";
    private static final int LAST_MESSAGE_PREVIEW_LIMIT = 200;
    private static final String CHAT_IMAGE_PREFIX = "chat/images/";
    private static final String CHAT_FILE_PREFIX = "chat/files/";
    private static final String CHAT_VIDEO_PREFIX = "chat/videos/";

    private final ChatSessionService chatSessionService;
    private final ChatParticipantService chatParticipantService;
    private final ChatMessageService chatMessageService;
    private final AnimalService animalService;
    private final AnimalMediaService animalMediaService;
    private final AdoptionApplicationService adoptionApplicationService;
    private final OrganizationService organizationService;
    private final OrganizationAdminService organizationAdminService;
    private final UserService userService;
    private final UserProfileService userProfileService;
    private final MinioStorageService minioStorageService;
    private final ChatRealtimeNotifier chatRealtimeNotifier;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppChatSessionResp createOrGetConsultation(Long userId, AppChatConsultationCreateReq req) {
        AnimalEntity animal = animalService.lambdaQuery()
                .eq(AnimalEntity::getId, req.getAnimalId())
                .in(AnimalEntity::getStatus, PUBLIC_VISIBLE_ANIMAL_STATUSES)
                .one();
        if (animal == null) {
            throw exception(CHAT_ANIMAL_NOT_CONSULTABLE);
        }

        OrganizationEntity organization = organizationService.getById(animal.getOrganizationId());
        if (organization == null || !Objects.equals(organization.getStatus(), ORGANIZATION_STATUS_ACTIVE)) {
            throw exception(CHAT_ORGANIZATION_NOT_CONSULTABLE);
        }

        ChatSessionEntity existing = findConsultationSession(userId, animal.getId(), organization.getId());
        if (existing != null) {
            return toSessionResp(userId, existing);
        }

        OrganizationAdminEntity admin = organizationAdminService.lambdaQuery()
                .eq(OrganizationAdminEntity::getOrganizationId, organization.getId())
                .eq(OrganizationAdminEntity::getStatus, ChatConstants.ORGANIZATION_ADMIN_STATUS_ACTIVE)
                .orderByAsc(OrganizationAdminEntity::getId)
                .last("LIMIT 1")
                .one();
        if (admin == null) {
            throw exception(CHAT_ORGANIZATION_RECEPTIONIST_MISSING);
        }

        LocalDateTime now = LocalDateTime.now();
        ChatSessionEntity session = new ChatSessionEntity();
        session.setSessionType(ChatConstants.SESSION_TYPE_PRIVATE);
        session.setSessionName("关于 " + animal.getName() + " 的咨询");
        session.setBusinessType(ChatConstants.BUSINESS_TYPE_ANIMAL_CONSULTATION);
        session.setAnimalId(animal.getId());
        session.setOrganizationId(organization.getId());
        session.setCreatedBy(userId);
        session.setStatus(ChatConstants.SESSION_STATUS_ACTIVE);
        session.setCreatedAt(now);
        session.setUpdatedAt(now);

        try {
            chatSessionService.save(session);
        } catch (DuplicateKeyException ex) {
            ChatSessionEntity duplicated = findConsultationSession(userId, animal.getId(), organization.getId());
            if (duplicated != null) {
                return toSessionResp(userId, duplicated);
            }
            throw ex;
        }

        saveParticipant(session.getId(), userId, now);
        if (!Objects.equals(userId, admin.getUserId())) {
            saveParticipant(session.getId(), admin.getUserId(), now);
        }
        return toSessionResp(userId, session);
    }

    @Override
    public IPage<AppChatSessionResp> pageSessions(Long userId, AppChatSessionPageReq req) {
        List<Long> sessionIds = chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getUserId, userId)
                .list()
                .stream()
                .map(ChatParticipantEntity::getSessionId)
                .filter(Objects::nonNull)
                .toList();
        Page<AppChatSessionResp> result = Page.of(req.getPageNo(), req.getPageSize(), 0);
        if (CollectionUtils.isEmpty(sessionIds)) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        IPage<ChatSessionEntity> page = chatSessionService.lambdaQuery()
                .in(ChatSessionEntity::getId, sessionIds)
                .eq(ChatSessionEntity::getStatus, ChatConstants.SESSION_STATUS_ACTIVE)
                .orderByDesc(ChatSessionEntity::getLastMessageAt)
                .orderByDesc(ChatSessionEntity::getUpdatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        result.setTotal(page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(session -> toSessionResp(userId, session))
                .toList());
        return result;
    }

    @Override
    public AppChatSessionDetailResp detail(Long userId, Long sessionId) {
        ChatSessionEntity session = requireParticipantSession(userId, sessionId);
        AppChatSessionDetailResp resp = new AppChatSessionDetailResp();
        fillSessionResp(userId, session, resp);
        return resp;
    }

    @Override
    public IPage<AppChatMessageResp> pageMessages(Long userId, Long sessionId, AppChatMessagePageReq req) {
        requireParticipantSession(userId, sessionId);

        IPage<ChatMessageEntity> page = chatMessageService.lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId)
                .orderByDesc(ChatMessageEntity::getSendAt)
                .orderByDesc(ChatMessageEntity::getId)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        List<ChatMessageEntity> messages = new ArrayList<>(page.getRecords());
        Collections.reverse(messages);
        Page<AppChatMessageResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(messages.stream()
                .map(message -> toMessageResp(userId, message))
                .toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppChatMessageResp sendMessage(Long userId, Long sessionId, AppChatMessageSendReq req) {
        return sendMessage(userId, sessionId, req, ChatConstants.SENDER_TYPE_USER);
    }

    private AppChatMessageResp sendMessage(Long userId, Long sessionId, AppChatMessageSendReq req, String senderType) {
        ChatSessionEntity session = requireParticipantSession(userId, sessionId);
        if (!Objects.equals(session.getStatus(), ChatConstants.SESSION_STATUS_ACTIVE)) {
            throw exception(CHAT_SESSION_CLOSED);
        }

        String contentType = normalizeText(req.getContentType());
        if (!isSupportedContentType(contentType)) {
            throw exception(CHAT_CONTENT_TYPE_UNSUPPORTED);
        }
        String content = normalizeText(req.getContent());
        if (ChatConstants.CONTENT_TYPE_TEXT.equals(contentType) && !StringUtils.hasText(content)) {
            throw exception(CHAT_CONTENT_EMPTY);
        }
        if (!ChatConstants.CONTENT_TYPE_TEXT.equals(contentType)) {
            validateAttachmentMessage(contentType, req);
        }

        LocalDateTime now = LocalDateTime.now();
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(sessionId);
        message.setSenderId(userId);
        message.setSenderType(senderType);
        message.setContent(content);
        message.setContentType(contentType);
        message.setAttachmentObjectName(normalizeText(req.getAttachmentObjectName()));
        message.setAttachmentName(normalizeText(req.getAttachmentName()));
        message.setAttachmentSize(req.getAttachmentSize());
        message.setAttachmentMimeType(normalizeText(req.getAttachmentMimeType()));
        message.setSendAt(now);
        chatMessageService.save(message);

        session.setLastMessageId(message.getId());
        session.setLastMessagePreview(buildLastMessagePreview(message));
        session.setLastMessageAt(now);
        session.setUpdatedAt(now);
        chatSessionService.updateById(session);

        chatRealtimeNotifier.notifyMessage(session, message);
        return toMessageResp(userId, message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long sessionId) {
        requireParticipantSession(userId, sessionId);
        LocalDateTime now = LocalDateTime.now();
        chatParticipantService.lambdaUpdate()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .eq(ChatParticipantEntity::getUserId, userId)
                .set(ChatParticipantEntity::getLastReadAt, now)
                .update();
        chatRealtimeNotifier.notifyRead(sessionId, userId, now);
    }

    @Override
    public Long unreadCount(Long userId) {
        List<ChatParticipantEntity> participants = chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getUserId, userId)
                .list();
        if (CollectionUtils.isEmpty(participants)) {
            return 0L;
        }
        return participants.stream()
                .mapToLong(participant -> unreadCount(userId, participant))
                .sum();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgChatSessionResp orgCreateOrGetConsultation(Long operatorId, OrgChatConsultationCreateReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        AdoptionApplicationEntity application = adoptionApplicationService.getById(req.getApplicationId());
        if (application == null
                || !Objects.equals(application.getOrganizationId(), req.getOrganizationId())
                || !Objects.equals(application.getUserId(), req.getUserId())
                || !Objects.equals(application.getAnimalId(), req.getAnimalId())) {
            throw exception(CHAT_ADOPTION_APPLICATION_MISMATCH);
        }
        UserEntity applicant = userService.getById(req.getUserId());
        if (applicant == null) {
            throw exception(CHAT_APPLICANT_NOT_FOUND);
        }
        AnimalEntity animal = animalService.lambdaQuery()
                .eq(AnimalEntity::getId, req.getAnimalId())
                .eq(AnimalEntity::getOrganizationId, req.getOrganizationId())
                .one();
        if (animal == null) {
            throw exception(CHAT_ANIMAL_NOT_IN_ORGANIZATION);
        }

        ChatSessionEntity existing = findConsultationSession(req.getUserId(), req.getAnimalId(), req.getOrganizationId());
        if (existing != null) {
            ensureParticipant(existing.getId(), operatorId);
            return toOrgSessionResp(operatorId, existing);
        }

        LocalDateTime now = LocalDateTime.now();
        ChatSessionEntity session = new ChatSessionEntity();
        session.setSessionType(ChatConstants.SESSION_TYPE_PRIVATE);
        session.setSessionName("关于 " + animal.getName() + " 的咨询");
        session.setBusinessType(ChatConstants.BUSINESS_TYPE_ANIMAL_CONSULTATION);
        session.setAnimalId(animal.getId());
        session.setOrganizationId(req.getOrganizationId());
        session.setCreatedBy(req.getUserId());
        session.setStatus(ChatConstants.SESSION_STATUS_ACTIVE);
        session.setCreatedAt(now);
        session.setUpdatedAt(now);

        try {
            chatSessionService.save(session);
        } catch (DuplicateKeyException ex) {
            ChatSessionEntity duplicated = findConsultationSession(req.getUserId(), req.getAnimalId(), req.getOrganizationId());
            if (duplicated != null) {
                ensureParticipant(duplicated.getId(), operatorId);
                return toOrgSessionResp(operatorId, duplicated);
            }
            throw ex;
        }

        saveParticipant(session.getId(), req.getUserId(), now);
        if (!Objects.equals(operatorId, req.getUserId())) {
            saveParticipant(session.getId(), operatorId, now);
        }
        chatRealtimeNotifier.notifySessionUpdated(session);
        return toOrgSessionResp(operatorId, session);
    }

    @Override
    public IPage<OrgChatSessionResp> orgPageSessions(Long operatorId, OrgChatSessionPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        IPage<ChatSessionEntity> page = chatSessionService.lambdaQuery()
                .eq(ChatSessionEntity::getOrganizationId, req.getOrganizationId())
                .eq(req.getStatus() != null, ChatSessionEntity::getStatus, req.getStatus())
                .orderByDesc(ChatSessionEntity::getLastMessageAt)
                .orderByDesc(ChatSessionEntity::getUpdatedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<OrgChatSessionResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(session -> toOrgSessionResp(operatorId, session))
                .toList());
        return result;
    }

    @Override
    public OrgChatSessionResp orgDetail(Long operatorId, Long sessionId, Long organizationId) {
        ChatSessionEntity session = requireOrgManageableSession(operatorId, sessionId, organizationId);
        ensureParticipant(sessionId, operatorId);
        return toOrgSessionResp(operatorId, session);
    }

    @Override
    public IPage<OrgChatMessageResp> orgPageMessages(Long operatorId, Long sessionId, OrgChatMessagePageReq req) {
        ChatSessionEntity session = requireOrgManageableSession(operatorId, sessionId, req.getOrganizationId());
        ensureParticipant(sessionId, operatorId);

        IPage<ChatMessageEntity> page = chatMessageService.lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId)
                .orderByDesc(ChatMessageEntity::getSendAt)
                .orderByDesc(ChatMessageEntity::getId)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        List<ChatMessageEntity> messages = new ArrayList<>(page.getRecords());
        Collections.reverse(messages);
        Page<OrgChatMessageResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(messages.stream()
                .map(message -> toOrgMessageResp(operatorId, session, message))
                .toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgChatMessageResp orgSendMessage(Long operatorId, Long sessionId, OrgChatMessageSendReq req) {
        ChatSessionEntity session = requireOrgManageableSession(operatorId, sessionId, req.getOrganizationId());
        ensureParticipant(sessionId, operatorId);

        AppChatMessageSendReq sendReq = new AppChatMessageSendReq();
        sendReq.setContentType(StringUtils.hasText(req.getContentType()) ? req.getContentType() : ChatConstants.CONTENT_TYPE_TEXT);
        sendReq.setContent(req.getContent());
        sendReq.setAttachmentObjectName(req.getAttachmentObjectName());
        sendReq.setAttachmentName(req.getAttachmentName());
        sendReq.setAttachmentSize(req.getAttachmentSize());
        sendReq.setAttachmentMimeType(req.getAttachmentMimeType());
        AppChatMessageResp appResp = sendMessage(operatorId, sessionId, sendReq, ChatConstants.SENDER_TYPE_ORG_ADMIN);

        ChatMessageEntity message = chatMessageService.getById(appResp.getId());
        return toOrgMessageResp(operatorId, session, message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgMarkRead(Long operatorId, Long sessionId, Long organizationId) {
        requireOrgManageableSession(operatorId, sessionId, organizationId);
        ensureParticipant(sessionId, operatorId);
        markRead(operatorId, sessionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orgCloseSession(Long operatorId, Long sessionId, Long organizationId) {
        ChatSessionEntity session = requireOrgManageableSession(operatorId, sessionId, organizationId);
        session.setStatus(0);
        session.setUpdatedAt(LocalDateTime.now());
        chatSessionService.updateById(session);
        chatRealtimeNotifier.notifySessionUpdated(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppChatMessageResp sendRealtimeMessage(Long userId, Long sessionId, AppChatMessageSendReq req) {
        ChatSessionEntity session = chatSessionService.getById(sessionId);
        if (session == null) {
            throw exception(CHAT_SESSION_NOT_FOUND);
        }
        return sendMessage(userId, sessionId, req, ChatConstants.SENDER_TYPE_USER);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgChatMessageResp sendRealtimeOrgMessage(Long operatorId, Long sessionId, AppChatMessageSendReq req) {
        ChatSessionEntity session = chatSessionService.getById(sessionId);
        if (session == null) {
            throw exception(CHAT_SESSION_NOT_FOUND);
        }
        if (!organizationAdminService.canManage(operatorId, session.getOrganizationId())) {
            throw exception(CHAT_ORGANIZATION_FORBIDDEN);
        }
        ensureParticipant(sessionId, operatorId);
        AppChatMessageResp appResp = sendMessage(operatorId, sessionId, req, ChatConstants.SENDER_TYPE_ORG_ADMIN);
        ChatMessageEntity message = chatMessageService.getById(appResp.getId());
        return toOrgMessageResp(operatorId, session, message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRealtimeRead(Long userId, Long sessionId) {
        ChatSessionEntity session = chatSessionService.getById(sessionId);
        if (session != null && organizationAdminService.canManage(userId, session.getOrganizationId())) {
            ensureParticipant(sessionId, userId);
        }
        markRead(userId, sessionId);
    }

    public AppChatSessionResp toAppSessionResp(Long userId, ChatSessionEntity session) {
        return toSessionResp(userId, session);
    }

    public AppChatMessageResp toAppMessageResp(Long currentUserId, ChatMessageEntity message) {
        return toMessageResp(currentUserId, message);
    }

    private OrgChatSessionResp toOrgSessionResp(Long operatorId, ChatSessionEntity session) {
        UserEntity applicant = userService.getById(session.getCreatedBy());
        UserProfileEntity applicantProfile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, session.getCreatedBy())
                .last("LIMIT 1")
                .one();
        AnimalEntity animal = session.getAnimalId() == null ? null : animalService.getById(session.getAnimalId());
        OrganizationEntity organization = session.getOrganizationId() == null ? null : organizationService.getById(session.getOrganizationId());
        ChatParticipantEntity participant = currentParticipant(operatorId, session.getId());

        OrgChatSessionResp resp = new OrgChatSessionResp();
        resp.setSessionId(session.getId());
        resp.setUserId(session.getCreatedBy());
        resp.setUserName(displayUserName(applicant, applicantProfile));
        resp.setUserAvatar(resolveObjectUrl(applicantProfile == null ? null : applicantProfile.getAvatar()));
        resp.setApplicationId(findApplicationId(session));
        resp.setAnimalId(session.getAnimalId());
        resp.setAnimalName(animal == null ? null : animal.getName());
        resp.setAnimalCoverUrl(resolveAnimalCover(session.getAnimalId()));
        resp.setOrganizationId(session.getOrganizationId());
        resp.setOrganizationName(organization == null ? null : organization.getName());
        resp.setLastMessagePreview(session.getLastMessagePreview());
        resp.setLastMessageAt(session.getLastMessageAt());
        resp.setUnreadCount(unreadCount(operatorId,
                ChatConstants.SENDER_TYPE_ORG_ADMIN,
                participant == null ? transientParticipant(session.getId()) : participant));
        resp.setStatus(session.getStatus());
        resp.setCreatedAt(session.getCreatedAt());
        return resp;
    }

    private Long findApplicationId(ChatSessionEntity session) {
        if (session.getCreatedBy() == null || session.getAnimalId() == null || session.getOrganizationId() == null) {
            return null;
        }
        AdoptionApplicationEntity application = adoptionApplicationService.lambdaQuery()
                .eq(AdoptionApplicationEntity::getUserId, session.getCreatedBy())
                .eq(AdoptionApplicationEntity::getAnimalId, session.getAnimalId())
                .eq(AdoptionApplicationEntity::getOrganizationId, session.getOrganizationId())
                .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                .orderByDesc(AdoptionApplicationEntity::getId)
                .last("LIMIT 1")
                .one();
        return application == null ? null : application.getId();
    }

    private OrgChatMessageResp toOrgMessageResp(Long operatorId, ChatSessionEntity session, ChatMessageEntity message) {
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, message.getSenderId())
                .last("LIMIT 1")
                .one();
        UserEntity user = userService.getById(message.getSenderId());

        OrgChatMessageResp resp = new OrgChatMessageResp();
        resp.setId(message.getId());
        resp.setSessionId(message.getSessionId());
        resp.setSenderId(message.getSenderId());
        resp.setSenderName(displayUserName(user, profile));
        resp.setSenderAvatar(resolveObjectUrl(profile == null ? null : profile.getAvatar()));
        resp.setSenderType(resolveSenderType(message));
        resp.setFromSelf(isSelfMessage(operatorId, ChatConstants.SENDER_TYPE_ORG_ADMIN, message));
        resp.setContentType(message.getContentType());
        resp.setContent(message.getContent());
        fillOrgMessageAttachment(resp, message);
        resp.setSendAt(message.getSendAt());
        return resp;
    }

    private ChatSessionEntity requireOrgManageableSession(Long operatorId, Long sessionId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(CHAT_ORGANIZATION_ID_INVALID);
        }
        checkOrganizationAccess(operatorId, organizationId);
        ChatSessionEntity session = chatSessionService.getById(sessionId);
        if (session == null || !Objects.equals(session.getOrganizationId(), organizationId)) {
            throw exception(CHAT_SESSION_NOT_IN_ORGANIZATION);
        }
        return session;
    }

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(CHAT_ORGANIZATION_FORBIDDEN);
        }
    }

    private void ensureParticipant(Long sessionId, Long userId) {
        boolean exists = chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .eq(ChatParticipantEntity::getUserId, userId)
                .count() > 0;
        if (exists) {
            return;
        }
        saveParticipant(sessionId, userId, LocalDateTime.now());
    }

    private ChatParticipantEntity transientParticipant(Long sessionId) {
        ChatParticipantEntity participant = new ChatParticipantEntity();
        participant.setSessionId(sessionId);
        return participant;
    }

    private ChatSessionEntity findConsultationSession(Long userId, Long animalId, Long organizationId) {
        return chatSessionService.lambdaQuery()
                .eq(ChatSessionEntity::getBusinessType, ChatConstants.BUSINESS_TYPE_ANIMAL_CONSULTATION)
                .eq(ChatSessionEntity::getCreatedBy, userId)
                .eq(ChatSessionEntity::getAnimalId, animalId)
                .eq(ChatSessionEntity::getOrganizationId, organizationId)
                .eq(ChatSessionEntity::getStatus, ChatConstants.SESSION_STATUS_ACTIVE)
                .one();
    }

    private void saveParticipant(Long sessionId, Long userId, LocalDateTime now) {
        ChatParticipantEntity participant = new ChatParticipantEntity();
        participant.setSessionId(sessionId);
        participant.setUserId(userId);
        participant.setJoinAt(now);
        participant.setLastReadAt(now);
        chatParticipantService.save(participant);
    }

    private ChatSessionEntity requireParticipantSession(Long userId, Long sessionId) {
        ChatSessionEntity session = chatSessionService.getById(sessionId);
        if (session == null || !Objects.equals(session.getStatus(), ChatConstants.SESSION_STATUS_ACTIVE)) {
            throw exception(CHAT_SESSION_NOT_FOUND);
        }
        boolean joined = chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .eq(ChatParticipantEntity::getUserId, userId)
                .count() > 0;
        if (!joined) {
            throw exception(CHAT_SESSION_ACCESS_DENIED);
        }
        return session;
    }

    private AppChatSessionResp toSessionResp(Long userId, ChatSessionEntity session) {
        AppChatSessionResp resp = new AppChatSessionResp();
        fillSessionResp(userId, session, resp);
        return resp;
    }

    private void fillSessionResp(Long userId, ChatSessionEntity session, AppChatSessionResp resp) {
        AnimalEntity animal = session.getAnimalId() == null ? null : animalService.getById(session.getAnimalId());
        OrganizationEntity organization = session.getOrganizationId() == null ? null : organizationService.getById(session.getOrganizationId());
        ChatParticipantEntity participant = currentParticipant(userId, session.getId());

        resp.setSessionId(session.getId());
        resp.setBusinessType(session.getBusinessType());
        resp.setSessionName(session.getSessionName());
        resp.setAnimalId(session.getAnimalId());
        resp.setAnimalName(animal == null ? null : animal.getName());
        resp.setAnimalCoverUrl(resolveAnimalCover(session.getAnimalId()));
        resp.setOrganizationId(session.getOrganizationId());
        resp.setOrganizationName(organization == null ? null : organization.getName());
        resp.setPeerName(peerName(userId, session, organization));
        resp.setLastMessagePreview(session.getLastMessagePreview());
        resp.setLastMessageAt(session.getLastMessageAt());
        resp.setUnreadCount(participant == null ? 0L : unreadCount(userId, ChatConstants.SENDER_TYPE_USER, participant));
    }

    private ChatParticipantEntity currentParticipant(Long userId, Long sessionId) {
        return chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .eq(ChatParticipantEntity::getUserId, userId)
                .one();
    }

    private long unreadCount(Long userId, ChatParticipantEntity participant) {
        return unreadCount(userId, ChatConstants.SENDER_TYPE_USER, participant);
    }

    private long unreadCount(Long userId, String senderType, ChatParticipantEntity participant) {
        if (participant == null || participant.getSessionId() == null) {
            return 0L;
        }
        return chatMessageService.lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, participant.getSessionId())
                .and(wrapper -> wrapper.ne(ChatMessageEntity::getSenderId, userId)
                        .or()
                        .ne(ChatMessageEntity::getSenderType, senderType))
                .gt(participant.getLastReadAt() != null, ChatMessageEntity::getSendAt, participant.getLastReadAt())
                .count();
    }

    private AppChatMessageResp toMessageResp(Long currentUserId, ChatMessageEntity message) {
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, message.getSenderId())
                .last("LIMIT 1")
                .one();
        UserEntity user = userService.getById(message.getSenderId());

        AppChatMessageResp resp = new AppChatMessageResp();
        resp.setId(message.getId());
        resp.setSessionId(message.getSessionId());
        resp.setSenderId(message.getSenderId());
        resp.setSenderName(displayUserName(user, profile));
        resp.setSenderAvatar(resolveObjectUrl(profile == null ? null : profile.getAvatar()));
        resp.setSenderType(resolveSenderType(message));
        resp.setFromSelf(isSelfMessage(currentUserId, ChatConstants.SENDER_TYPE_USER, message));
        resp.setContentType(message.getContentType());
        resp.setContent(message.getContent());
        fillAppMessageAttachment(resp, message);
        resp.setSendAt(message.getSendAt());
        return resp;
    }

    private boolean isSupportedContentType(String contentType) {
        return ChatConstants.CONTENT_TYPE_TEXT.equals(contentType)
                || ChatConstants.CONTENT_TYPE_IMAGE.equals(contentType)
                || ChatConstants.CONTENT_TYPE_FILE.equals(contentType)
                || ChatConstants.CONTENT_TYPE_VIDEO.equals(contentType);
    }

    /**
     * 校验附件消息的基础信息，确保聊天消息只引用聊天模块上传目录下的文件。
     */
    private void validateAttachmentMessage(String contentType, AppChatMessageSendReq req) {
        String objectName = normalizeText(req.getAttachmentObjectName());
        if (!StringUtils.hasText(objectName) || !StringUtils.hasText(req.getAttachmentName())) {
            throw exception(CHAT_ATTACHMENT_REQUIRED);
        }
        if (ChatConstants.CONTENT_TYPE_IMAGE.equals(contentType) && !objectName.startsWith(CHAT_IMAGE_PREFIX)) {
            throw exception(CHAT_ATTACHMENT_MODULE_INVALID);
        }
        if (ChatConstants.CONTENT_TYPE_FILE.equals(contentType) && !objectName.startsWith(CHAT_FILE_PREFIX)) {
            throw exception(CHAT_ATTACHMENT_MODULE_INVALID);
        }
        if (ChatConstants.CONTENT_TYPE_VIDEO.equals(contentType) && !objectName.startsWith(CHAT_VIDEO_PREFIX)) {
            throw exception(CHAT_ATTACHMENT_MODULE_INVALID);
        }
    }

    private void fillAppMessageAttachment(AppChatMessageResp resp, ChatMessageEntity message) {
        resp.setAttachmentObjectName(message.getAttachmentObjectName());
        resp.setAttachmentUrl(resolveObjectUrl(message.getAttachmentObjectName()));
        resp.setAttachmentName(message.getAttachmentName());
        resp.setAttachmentSize(message.getAttachmentSize());
        resp.setAttachmentMimeType(message.getAttachmentMimeType());
    }

    private void fillOrgMessageAttachment(OrgChatMessageResp resp, ChatMessageEntity message) {
        resp.setAttachmentObjectName(message.getAttachmentObjectName());
        resp.setAttachmentUrl(resolveObjectUrl(message.getAttachmentObjectName()));
        resp.setAttachmentName(message.getAttachmentName());
        resp.setAttachmentSize(message.getAttachmentSize());
        resp.setAttachmentMimeType(message.getAttachmentMimeType());
    }

    private String peerName(Long userId, ChatSessionEntity session, OrganizationEntity organization) {
        if (Objects.equals(userId, session.getCreatedBy())) {
            return organization == null ? "救助机构" : organization.getName();
        }
        UserEntity creator = userService.getById(session.getCreatedBy());
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, session.getCreatedBy())
                .last("LIMIT 1")
                .one();
        return displayUserName(creator, profile);
    }

    private boolean isSelfMessage(Long currentUserId, String currentSenderType, ChatMessageEntity message) {
        return Objects.equals(currentUserId, message.getSenderId())
                && Objects.equals(currentSenderType, resolveSenderType(message));
    }

    private String resolveSenderType(ChatMessageEntity message) {
        return StringUtils.hasText(message.getSenderType()) ? message.getSenderType() : ChatConstants.SENDER_TYPE_USER;
    }

    private String displayUserName(UserEntity user, UserProfileEntity profile) {
        if (profile != null && StringUtils.hasText(profile.getRealName())) {
            return profile.getRealName();
        }
        if (user == null) {
            return "用户";
        }
        if (StringUtils.hasText(user.getUsername())) {
            return user.getUsername();
        }
        if (StringUtils.hasText(user.getPhone())) {
            return user.getPhone();
        }
        return "用户" + user.getId();
    }

    private String resolveAnimalCover(Long animalId) {
        if (animalId == null) {
            return null;
        }
        AnimalMediaEntity media = animalMediaService.lambdaQuery()
                .eq(AnimalMediaEntity::getAnimalId, animalId)
                .eq(AnimalMediaEntity::getMediaType, MEDIA_TYPE_IMAGE)
                .orderByDesc(AnimalMediaEntity::getIsCover)
                .orderByDesc(AnimalMediaEntity::getUploadedAt)
                .last("LIMIT 1")
                .one();
        return resolveObjectUrl(media == null ? null : media.getMediaUrl());
    }

    private String resolveObjectUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim();
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return normalized;
        }
        try {
            return minioStorageService.getPresignedUrl(normalized, 24);
        } catch (RuntimeException ex) {
            log.warn("聊天模块文件URL生成失败, objectName={}", normalized);
            return null;
        }
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private String preview(String content) {
        if (content.length() <= LAST_MESSAGE_PREVIEW_LIMIT) {
            return content;
        }
        return content.substring(0, LAST_MESSAGE_PREVIEW_LIMIT);
    }

    private String buildLastMessagePreview(ChatMessageEntity message) {
        if (ChatConstants.CONTENT_TYPE_IMAGE.equals(message.getContentType())) {
            return "[图片]" + optionalAttachmentName(message);
        }
        if (ChatConstants.CONTENT_TYPE_FILE.equals(message.getContentType())) {
            return "[文件]" + optionalAttachmentName(message);
        }
        if (ChatConstants.CONTENT_TYPE_VIDEO.equals(message.getContentType())) {
            return "[视频]" + optionalAttachmentName(message);
        }
        return preview(message.getContent() == null ? "" : message.getContent());
    }

    private String optionalAttachmentName(ChatMessageEntity message) {
        return StringUtils.hasText(message.getAttachmentName()) ? " " + message.getAttachmentName() : "";
    }
}
