package com.yu.petrescue.chat.service.impl;

import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.service.AnimalMediaService;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.chat.constant.ChatConstants;
import com.yu.petrescue.chat.dto.resp.AppChatMessageResp;
import com.yu.petrescue.chat.dto.resp.AppChatSessionResp;
import com.yu.petrescue.chat.dto.resp.ChatMessageEvent;
import com.yu.petrescue.chat.dto.resp.ChatReadEvent;
import com.yu.petrescue.chat.dto.resp.ChatSessionEvent;
import com.yu.petrescue.chat.dto.resp.OrgChatMessageResp;
import com.yu.petrescue.chat.dto.resp.OrgChatSessionResp;
import com.yu.petrescue.chat.entity.ChatMessageEntity;
import com.yu.petrescue.chat.entity.ChatParticipantEntity;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import com.yu.petrescue.chat.service.ChatMessageService;
import com.yu.petrescue.chat.service.ChatParticipantService;
import com.yu.petrescue.chat.service.ChatRealtimeNotifier;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.service.UserProfileService;
import com.yu.petrescue.user.service.UserService;
import com.yu.petrescue.common.service.MinioStorageService;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * 基于 STOMP 用户队列的聊天实时推送实现。
 */
@Service
@RequiredArgsConstructor
public class ChatRealtimeNotifierImpl implements ChatRealtimeNotifier {

    private static final int ORGANIZATION_ADMIN_STATUS_ACTIVE = 1;
    private static final String QUEUE_APP_MESSAGES = "/queue/chat/app/messages";
    private static final String QUEUE_APP_SESSIONS = "/queue/chat/app/sessions";
    private static final String QUEUE_ORG_MESSAGES = "/queue/chat/org/messages";
    private static final String QUEUE_ORG_SESSIONS = "/queue/chat/org/sessions";
    private static final String QUEUE_READ = "/queue/chat/read";

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatMessageService chatMessageService;
    private final ChatParticipantService chatParticipantService;
    private final OrganizationAdminService organizationAdminService;
    private final AdoptionApplicationService adoptionApplicationService;
    private final UserService userService;
    private final UserProfileService userProfileService;
    private final AnimalService animalService;
    private final AnimalMediaService animalMediaService;
    private final OrganizationService organizationService;
    private final MinioStorageService minioStorageService;

    @Override
    public void notifyMessage(ChatSessionEntity session, ChatMessageEntity message) {
        Long appRecipientId = session.getCreatedBy();
        if (appRecipientId != null && appRecipientId > 0) {
            AppChatMessageResp messageResp = toAppMessageResp(appRecipientId, message);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(appRecipientId),
                    QUEUE_APP_MESSAGES,
                    new ChatMessageEvent(session.getId(), messageResp));
            AppChatSessionResp sessionResp = toAppSessionResp(appRecipientId, session);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(appRecipientId),
                    QUEUE_APP_SESSIONS,
                    new ChatSessionEvent(session.getId(), sessionResp));
        }

        for (Long recipientId : organizationAdminUserIds(session.getOrganizationId())) {
            OrgChatMessageResp messageResp = toOrgMessageResp(recipientId, session, message);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(recipientId),
                    QUEUE_ORG_MESSAGES,
                    new ChatMessageEvent(session.getId(), messageResp));
            OrgChatSessionResp sessionResp = toOrgSessionResp(recipientId, session);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(recipientId),
                    QUEUE_ORG_SESSIONS,
                    new ChatSessionEvent(session.getId(), sessionResp));
        }
    }

    @Override
    public void notifySessionUpdated(ChatSessionEntity session) {
        Long appRecipientId = session.getCreatedBy();
        if (appRecipientId != null && appRecipientId > 0) {
            AppChatSessionResp sessionResp = toAppSessionResp(appRecipientId, session);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(appRecipientId),
                    QUEUE_APP_SESSIONS,
                    new ChatSessionEvent(session.getId(), sessionResp));
        }
        for (Long recipientId : organizationAdminUserIds(session.getOrganizationId())) {
            OrgChatSessionResp sessionResp = toOrgSessionResp(recipientId, session);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(recipientId),
                    QUEUE_ORG_SESSIONS,
                    new ChatSessionEvent(session.getId(), sessionResp));
        }
    }

    @Override
    public void notifyRead(Long sessionId, Long readerId, LocalDateTime readAt) {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(sessionId);
        for (Long recipientId : participantUserIds(sessionId)) {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(recipientId),
                    QUEUE_READ,
                    new ChatReadEvent(sessionId, readerId, readAt));
        }
    }

    private Set<Long> organizationAdminUserIds(Long organizationId) {
        Set<Long> recipientIds = new LinkedHashSet<>();
        if (organizationId != null) {
            List<OrganizationAdminEntity> admins = organizationAdminService.lambdaQuery()
                    .eq(OrganizationAdminEntity::getOrganizationId, organizationId)
                    .eq(OrganizationAdminEntity::getStatus, ORGANIZATION_ADMIN_STATUS_ACTIVE)
                    .list();
            if (!CollectionUtils.isEmpty(admins)) {
                admins.stream()
                        .map(OrganizationAdminEntity::getUserId)
                        .filter(id -> id != null && id > 0)
                        .forEach(recipientIds::add);
            }
        }
        return recipientIds;
    }

    private List<Long> participantUserIds(Long sessionId) {
        return chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .list()
                .stream()
                .map(ChatParticipantEntity::getUserId)
                .filter(id -> id != null && id > 0)
                .toList();
    }

    private AppChatMessageResp toAppMessageResp(Long currentUserId, ChatMessageEntity message) {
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

    private OrgChatMessageResp toOrgMessageResp(Long recipientId, ChatSessionEntity session, ChatMessageEntity message) {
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
        resp.setFromSelf(isSelfMessage(recipientId, ChatConstants.SENDER_TYPE_ORG_ADMIN, message));
        resp.setContentType(message.getContentType());
        resp.setContent(message.getContent());
        fillOrgMessageAttachment(resp, message);
        resp.setSendAt(message.getSendAt());
        return resp;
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

    private AppChatSessionResp toAppSessionResp(Long userId, ChatSessionEntity session) {
        AnimalEntity animal = session.getAnimalId() == null ? null : animalService.getById(session.getAnimalId());
        OrganizationEntity organization = session.getOrganizationId() == null ? null : organizationService.getById(session.getOrganizationId());

        AppChatSessionResp resp = new AppChatSessionResp();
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
        resp.setUnreadCount(unreadCount(userId, ChatConstants.SENDER_TYPE_USER, session.getId()));
        return resp;
    }

    private OrgChatSessionResp toOrgSessionResp(Long recipientId, ChatSessionEntity session) {
        UserEntity applicant = userService.getById(session.getCreatedBy());
        UserProfileEntity applicantProfile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, session.getCreatedBy())
                .last("LIMIT 1")
                .one();
        AnimalEntity animal = session.getAnimalId() == null ? null : animalService.getById(session.getAnimalId());
        OrganizationEntity organization = session.getOrganizationId() == null ? null : organizationService.getById(session.getOrganizationId());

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
        resp.setUnreadCount(unreadCount(recipientId, ChatConstants.SENDER_TYPE_ORG_ADMIN, session.getId()));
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

    private long unreadCount(Long userId, String senderType, Long sessionId) {
        ChatParticipantEntity participant = chatParticipantService.lambdaQuery()
                .eq(ChatParticipantEntity::getSessionId, sessionId)
                .eq(ChatParticipantEntity::getUserId, userId)
                .one();
        return chatMessageService.lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId)
                .and(wrapper -> wrapper.ne(ChatMessageEntity::getSenderId, userId)
                        .or()
                        .ne(ChatMessageEntity::getSenderType, senderType))
                .gt(participant != null && participant.getLastReadAt() != null,
                        ChatMessageEntity::getSendAt,
                        participant == null ? null : participant.getLastReadAt())
                .count();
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
                .eq(AnimalMediaEntity::getMediaType, "image")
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
            return null;
        }
    }
}
