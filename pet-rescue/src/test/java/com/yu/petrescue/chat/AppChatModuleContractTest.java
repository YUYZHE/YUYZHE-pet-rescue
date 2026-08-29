package com.yu.petrescue.chat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppChatModuleContractTest {

    @Test
    void chatSessionSchemaKeepsAnimalConsultationContext() throws IOException {
        String schema = readSource("src/main/resources/db/init/pr_init_schema.sql");

        assertThat(schema).contains(
                "business_type VARCHAR(30) NOT NULL DEFAULT 'general'",
                "animal_id BIGINT UNSIGNED NULL COMMENT '咨询关联动物ID",
                "organization_id BIGINT UNSIGNED NULL COMMENT '咨询关联机构ID",
                "last_message_id BIGINT UNSIGNED NULL COMMENT '最后一条消息ID",
                "last_message_preview VARCHAR(200) NULL COMMENT '最后消息摘要'",
                "last_message_at DATETIME NULL COMMENT '最后消息时间'",
                "sender_type VARCHAR(20) NOT NULL DEFAULT 'user'",
                "uk_pr_chat_consultation_creator_animal_org");
    }

    @Test
    void chatMessageSupportsImageAndFileAttachments() throws IOException {
        String schema = readSource("src/main/resources/db/init/pr_init_schema.sql");
        String migration = readSource("src/main/resources/db/migration/20260508_add_chat_message_attachments.sql");
        String entity = readSource("src/main/java/com/yu/petrescue/chat/entity/ChatMessageEntity.java");
        String constants = readSource("src/main/java/com/yu/petrescue/chat/constant/ChatConstants.java");
        String appReq = readSource("src/main/java/com/yu/petrescue/chat/dto/req/AppChatMessageSendReq.java");
        String appResp = readSource("src/main/java/com/yu/petrescue/chat/dto/resp/AppChatMessageResp.java");
        String orgResp = readSource("src/main/java/com/yu/petrescue/chat/dto/resp/OrgChatMessageResp.java");
        String service = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatServiceImpl.java");
        String notifier = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatRealtimeNotifierImpl.java");
        String modules = readSource("src/main/java/com/yu/petrescue/common/entity/enums/BusinessModuleEnum.java");
        String yaml = readSource("src/main/resources/application.yaml");

        assertThat(schema).contains(
                "attachment_object_name VARCHAR(500) NULL COMMENT '附件对象名",
                "attachment_name VARCHAR(255) NULL COMMENT '附件原始文件名",
                "attachment_size BIGINT UNSIGNED NULL COMMENT '附件大小",
                "attachment_mime_type VARCHAR(120) NULL COMMENT '附件MIME类型'");
        assertThat(migration).contains(
                "ADD COLUMN attachment_object_name",
                "ADD COLUMN attachment_name",
                "ADD COLUMN attachment_size",
                "ADD COLUMN attachment_mime_type");
        assertThat(entity).contains(
                "private String attachmentObjectName",
                "private String attachmentName",
                "private Long attachmentSize",
                "private String attachmentMimeType");
        assertThat(constants).contains(
                "CONTENT_TYPE_IMAGE = \"image\"",
                "CONTENT_TYPE_FILE = \"file\"",
                "CONTENT_TYPE_VIDEO = \"video\"");
        assertThat(appReq).contains(
                "attachmentObjectName",
                "attachmentName",
                "attachmentSize",
                "attachmentMimeType");
        assertThat(appResp).contains(
                "attachmentObjectName",
                "attachmentUrl",
                "attachmentName",
                "attachmentSize",
                "attachmentMimeType");
        assertThat(orgResp).contains(
                "attachmentObjectName",
                "attachmentUrl",
                "attachmentName",
                "attachmentSize",
                "attachmentMimeType");
        assertThat(service).contains(
                "validateAttachmentMessage",
                "buildLastMessagePreview",
                "resolveObjectUrl(message.getAttachmentObjectName())");
        assertThat(notifier).contains("resolveObjectUrl(message.getAttachmentObjectName())");
        assertThat(modules).contains("CHAT_IMAGE", "CHAT_FILE", "CHAT_VIDEO");
        assertThat(yaml).contains("\"chat/images\"", "\"chat/files\"", "\"chat/videos\"");
    }

    @Test
    void appChatRestApiUsesCurrentUserAndBusinessDtos() throws IOException {
        String controller = readSource("src/main/java/com/yu/petrescue/chat/controller/app/AppChatController.java");
        String sendReq = readSource("src/main/java/com/yu/petrescue/chat/dto/req/AppChatMessageSendReq.java");
        String service = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatServiceImpl.java");

        assertThat(controller).contains(
                "@RequestMapping(\"/app/user/chats\")",
                "@PostMapping(\"/consultations\")",
                "@GetMapping(\"/sessions/page\")",
                "@PostMapping(\"/sessions/{sessionId}/messages\")",
                "StpUtil.getLoginIdAsLong()");
        assertThat(sendReq).doesNotContain("senderId", "sendAt");
        assertThat(service).contains(
                "message.setSenderId(userId)",
                "message.setSenderType(senderType)",
                "sendMessage(userId, sessionId, req, ChatConstants.SENDER_TYPE_USER)");
    }

    @Test
    void generatedChatCrudRequestsAreRemoved() {
        assertThat(Path.of("src/main/java/com/yu/petrescue/chat/dto/req/ChatMessageCreateReq.java")).doesNotExist();
        assertThat(Path.of("src/main/java/com/yu/petrescue/chat/dto/req/ChatSessionCreateReq.java")).doesNotExist();
        assertThat(Path.of("src/main/java/com/yu/petrescue/chat/dto/req/ChatParticipantCreateReq.java")).doesNotExist();
    }

    @Test
    void orgChatApiUsesOrgDtosAndUnifiedChatService() throws IOException {
        String controller = readSource("src/main/java/com/yu/petrescue/chat/controller/orgadmin/OrgAdminChatController.java");
        String service = readSource("src/main/java/com/yu/petrescue/chat/service/ChatService.java");
        String serviceImpl = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatServiceImpl.java");

        assertThat(controller).contains(
                "@RequestMapping(\"/org-admin/chats\")",
                "@PostMapping(\"/consultations\")",
                "@GetMapping(\"/sessions/page\")",
                "@GetMapping(\"/sessions/{sessionId}/messages\")",
                "@PostMapping(\"/sessions/{sessionId}/messages\")",
                "StpUtil.getLoginIdAsLong()");
        assertThat(service).contains(
                "orgCreateOrGetConsultation",
                "orgPageSessions",
                "orgPageMessages",
                "orgSendMessage",
                "orgMarkRead");
        assertThat(serviceImpl).contains("organizationAdminService.canManage");
    }

    @Test
    void websocketChatUsesAuthenticatedPrivateQueues() throws IOException {
        String wsController = readSource("src/main/java/com/yu/petrescue/chat/controller/ws/ChatWsController.java");
        String notifier = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatRealtimeNotifierImpl.java");
        String interceptor = readSource("src/main/java/com/yu/petrescue/config/WebSocketAuthChannelInterceptor.java");

        assertThat(wsController).contains(
                "@MessageMapping(\"/chat.send\")",
                "@MessageMapping(\"/chat.read\")",
                "Principal principal");
        assertThat(notifier).contains(
                "convertAndSendToUser",
                "\"/queue/chat/app/messages\"",
                "\"/queue/chat/app/sessions\"",
                "\"/queue/chat/org/messages\"",
                "\"/queue/chat/org/sessions\"",
                "\"/queue/chat/read\"");
        assertThat(interceptor).contains(
                "StpUtil.getLoginIdByToken",
                "Authorization",
                "MessageHeaderAccessor.getAccessor",
                "accessor.setUser");
        assertThat(interceptor).doesNotContain("StompHeaderAccessor.wrap(message)");
    }

    @Test
    void websocketChatSeparatesAppAndOrgRealtimeViews() throws IOException {
        String notifier = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatRealtimeNotifierImpl.java");
        String wsReq = readSource("src/main/java/com/yu/petrescue/chat/dto/req/ChatWsMessageSendReq.java");
        String appMessageResp = readSource("src/main/java/com/yu/petrescue/chat/dto/resp/AppChatMessageResp.java");

        assertThat(notifier).contains(
                "QUEUE_APP_MESSAGES = \"/queue/chat/app/messages\"",
                "QUEUE_APP_SESSIONS = \"/queue/chat/app/sessions\"",
                "QUEUE_ORG_MESSAGES = \"/queue/chat/org/messages\"",
                "QUEUE_ORG_SESSIONS = \"/queue/chat/org/sessions\"",
                "toOrgMessageResp(recipientId, session, message)",
                "toOrgSessionResp(recipientId, session)");
        assertThat(notifier).contains(
                "AppChatMessageResp",
                "AppChatSessionResp",
                "OrgChatMessageResp",
                "OrgChatSessionResp");
        assertThat(wsReq).contains("senderType");
        assertThat(appMessageResp).contains("senderType");
    }

    @Test
    void frontendChatSocketSendsExplicitScopeAndRendersBySenderType() throws IOException {
        String adminSocket = readSource("../pet-rescue-admin/src/utils/chatSocket.ts");
        String appSocket = readSource("../pet-rescue-mb/src/utils/chatSocket.ts");
        String adminDetail = readSource("../pet-rescue-admin/src/views/org/chats/detail.vue");
        String appDetail = readSource("../pet-rescue-mb/src/views/message/detail.vue");

        assertThat(adminSocket).contains(
                "destination: `/app/chat/${scope}/send`",
                "senderType: scope === 'org' ? 'org_admin' : 'user'");
        assertThat(appSocket).contains(
                "destination: `/app/chat/${scope}/send`",
                "senderType: scope === 'org' ? 'org_admin' : 'user'");
        assertThat(adminDetail).contains(
                "isOutgoingMessage",
                "message.senderType === 'org_admin'");
        assertThat(appDetail).contains(
                "isOutgoingMessage",
                "message.senderType === 'user'");
    }

    @Test
    void frontendChatViewsKeepScrollablePanelsAndRealtimeListAlerts() throws IOException {
        String adminDetail = readSource("../pet-rescue-admin/src/views/org/chats/detail.vue");
        String appDetail = readSource("../pet-rescue-mb/src/views/message/detail.vue");
        String orgList = readSource("../pet-rescue-admin/src/views/org/chats/index.vue");
        String appList = readSource("../pet-rescue-mb/src/views/message/index.vue");
        String adminTypes = readSource("../pet-rescue-admin/src/types/chat.ts");
        String appTypes = readSource("../pet-rescue-mb/src/types/chat.ts");
        String adminApi = readSource("../pet-rescue-admin/src/api/chat.ts");
        String appApi = readSource("../pet-rescue-mb/src/api/chat.ts");
        String adminSocket = readSource("../pet-rescue-admin/src/utils/chatSocket.ts");
        String appSocket = readSource("../pet-rescue-mb/src/utils/chatSocket.ts");
        String adminFile = readSource("../pet-rescue-admin/src/api/file.ts");
        String appFile = readSource("../pet-rescue-mb/src/api/file.ts");

        assertThat(adminDetail).contains(
                "height: calc(100vh - 180px)",
                "min-height: 0",
                "overflow-y: auto",
                "requestAnimationFrame",
                "scheduleScrollToBottom",
                "scrollToBottom('smooth')");
        assertThat(appDetail).contains(
                "h-screen",
                "overflow-hidden",
                "min-h-0",
                "requestAnimationFrame",
                "scheduleScrollToBottom",
                "scrollToBottom('smooth')");
        assertThat(orgList).contains(
                "ElNotification",
                "showNewMessageNotice",
                "onClick",
                "unreadCount");
        assertThat(appList).contains(
                "ChatSocketClient",
                "connectSocket",
                "onSession",
                "showNewMessageNotice",
                "newMessageNotice",
                "openNoticeSession",
                "unreadCount");
        assertThat(adminTypes).contains(
                "attachmentObjectName",
                "attachmentUrl",
                "attachmentName",
                "attachmentSize",
                "attachmentMimeType",
                "'file'");
        assertThat(appTypes).contains(
                "attachmentObjectName",
                "attachmentUrl",
                "attachmentName",
                "attachmentSize",
                "attachmentMimeType");
        assertThat(adminApi).contains("ChatMessageSendPayload", "attachmentObjectName");
        assertThat(appApi).contains("ChatMessageSendPayload", "attachmentObjectName");
        assertThat(adminSocket).contains("ChatMessageSendPayload", "sendMessage(sessionId: number, payload: ChatMessageSendPayload)");
        assertThat(appSocket).contains("ChatMessageSendPayload", "sendMessage(sessionId: number, payload: ChatMessageSendPayload)");
        assertThat(adminFile).contains("CHAT_IMAGE", "CHAT_FILE");
        assertThat(appFile).contains("CHAT_IMAGE", "CHAT_FILE");
        assertThat(adminDetail).contains(
                "uploadChatAttachment",
                "renderMessageContent",
                "attachmentUrl",
                "contentType === 'file'",
                "preview-src-list",
                "videoPreviewVisible",
                "openVideoPreview");
        assertThat(appDetail).contains(
                "uploadChatAttachment",
                "renderMessageContent",
                "attachmentUrl",
                "contentType === 'file'",
                "useMediaPreview",
                "openMediaPreview",
                "openMessageMediaPreview");
    }

    @Test
    void frontendChatGlobalEntrancesExposeUnreadAndBusinessJumps() throws IOException {
        String appRoot = readSource("../pet-rescue-mb/src/App.vue");
        String appLayout = readSource("../pet-rescue-mb/src/layouts/DefaultLayout.vue");
        Path appChatStorePath = Path.of("../pet-rescue-mb/src/stores/chat.ts");
        String adminLayout = readSource("../pet-rescue-admin/src/layouts/AdminLayout.vue");
        String adminDetail = readSource("../pet-rescue-admin/src/views/org/chats/detail.vue");
        String orgSessionResp = readSource("src/main/java/com/yu/petrescue/chat/dto/resp/OrgChatSessionResp.java");
        String chatService = readSource("src/main/java/com/yu/petrescue/chat/service/impl/ChatServiceImpl.java");
        String adminTypes = readSource("../pet-rescue-admin/src/types/chat.ts");
        assertThat(appChatStorePath).exists();
        String appChatStore = Files.readString(appChatStorePath);

        assertThat(appRoot).contains(
                "getChatUnreadCountApi",
                "ChatSocketClient",
                "newMessageNotice",
                "openNoticeSession",
                "global-message-fab");
        assertThat(appLayout).contains(
                "useChatStore",
                "nav-badge");
        assertThat(appChatStore).contains(
                "unreadCount",
                "setUnreadCount");
        assertThat(adminLayout).contains(
                "ChatSocketClient",
                "chatUnreadCount",
                "openChatCenter",
                "新的咨询消息");
        assertThat(adminLayout).doesNotContain("/my/settings");
        assertThat(adminDetail).contains(
                "goAnimalDetail",
                "goApplicationDetail",
                "查看动物",
                "查看申请");
        assertThat(orgSessionResp).contains("private Long applicationId");
        assertThat(chatService).contains(
                "findApplicationId",
                "resp.setApplicationId");
        assertThat(adminTypes).contains("applicationId: number | null");
    }

    private String readSource(String path) throws IOException {
        return Files.readString(Path.of(path));
    }
}
