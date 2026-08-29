<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { ArrowLeft, FileText, Image as ImageIcon, LoaderCircle, Paperclip, Send } from 'lucide-vue-next';
import {
  getChatMessagesApi,
  getChatSessionDetailApi,
  markChatSessionReadApi,
  sendChatMessageApi
} from '@/api/chat';
import { uploadFileApi, type FileModule } from '@/api/file';
import { useAuthStore } from '@/stores/auth';
import type { ChatMessage, ChatMessageSendPayload, ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const loading = ref(false);
const sending = ref(false);
const session = ref<ChatSession | null>(null);
const messages = ref<ChatMessage[]>([]);
const inputText = ref('');
const messageListRef = ref<HTMLElement | null>(null);
const socketClient = ref<ChatSocketClient | null>(null);
const mediaInputRef = ref<HTMLInputElement | null>(null);
const fileInputRef = ref<HTMLInputElement | null>(null);
const uploading = ref(false);
const videoPreviewVisible = ref(false);
const videoPreviewUrl = ref('');

const sessionId = () => Number(route.params.sessionId);
const organizationId = () => Number(route.query.orgId || authStore.currentOrganizationId || 0);

const loadChat = async () => {
  const id = sessionId();
  const orgId = organizationId();
  if (!Number.isFinite(id) || !orgId) {
    await router.replace('/chats');
    return;
  }

  loading.value = true;
  try {
    const [detailRes, messageRes] = await Promise.all([
      getChatSessionDetailApi(id, orgId),
      getChatMessagesApi(id, { organizationId: orgId, pageNo: 1, pageSize: 50 })
    ]);
    session.value = detailRes.data;
    messages.value = messageRes.data.records || [];
    await markChatSessionReadApi(id, orgId).catch(() => undefined);
    connectSocket();
    await scrollToBottom();
    scheduleScrollToBottom();
  } finally {
    loading.value = false;
  }
};

const sendMessage = async () => {
  const content = inputText.value.trim();
  const id = sessionId();
  const orgId = organizationId();
  if (!content || sending.value || !Number.isFinite(id) || !orgId) return;

  await sendChatPayload({ contentType: 'text', content });
};

const sendChatPayload = async (payload: ChatMessageSendPayload) => {
  const id = sessionId();
  const orgId = organizationId();
  if (sending.value || !Number.isFinite(id) || !orgId) return;

  sending.value = true;
  try {
    if (socketClient.value?.sendMessage(id, payload)) {
      inputText.value = '';
      scrollToBottom('smooth');
      scheduleScrollToBottom('smooth');
      return;
    }
    const res = await sendChatMessageApi(id, orgId, payload);
    if (res.data) {
      await appendMessage(res.data);
      inputText.value = '';
    }
  } finally {
    sending.value = false;
  }
};

const openMediaPicker = () => {
  if (uploading.value) return;
  mediaInputRef.value?.click();
};

const openFilePicker = () => {
  if (uploading.value) return;
  fileInputRef.value?.click();
};

const handleMediaPicked = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  const contentType = file.type.startsWith('video/') ? 'video' : 'image';
  const module: FileModule = contentType === 'video' ? 'CHAT_VIDEO' : 'CHAT_IMAGE';
  await uploadChatAttachment(file, module, contentType);
};

const handleFilePicked = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  await uploadChatAttachment(file, 'CHAT_FILE', 'file');
};

const uploadChatAttachment = async (
  file: File,
  module: FileModule,
  contentType: 'image' | 'file' | 'video'
) => {
  if (uploading.value || sending.value) return;
  uploading.value = true;
  try {
    const res = await uploadFileApi(file, module);
    if (res.code !== 0 || !res.data?.objectName) {
      ElMessage.error(res.msg || '附件上传失败');
      return;
    }
    await sendChatPayload({
      contentType,
      content: inputText.value.trim(),
      attachmentObjectName: res.data.objectName,
      attachmentName: file.name,
      attachmentSize: file.size,
      attachmentMimeType: file.type || 'application/octet-stream'
    });
  } finally {
    uploading.value = false;
  }
};

const appendMessage = async (message: ChatMessage) => {
  if (messages.value.some((item) => item.id === message.id)) return;
  messages.value.push(message);
  await scrollToBottom('smooth');
  scheduleScrollToBottom('smooth');
};

const connectSocket = () => {
  if (socketClient.value || !authStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: authStore.accessToken,
    tokenName: authStore.tokenName,
    tokenPrefix: authStore.tokenPrefix,
    scope: 'org',
    onMessage: async (event) => {
      if (Number(event?.sessionId) !== sessionId() || !event?.message) return;
      const message = normalizeWsMessage(event.message);
      await appendMessage(message);
      if (!isOutgoingMessage(message)) {
        socketClient.value?.markRead(sessionId()) || await markChatSessionReadApi(sessionId(), organizationId()).catch(() => undefined);
      }
    },
    onSession: (event) => {
      if (Number(event?.sessionId) === sessionId() && event?.session) {
        session.value = normalizeWsSession(event.session);
      }
    }
  });
  socketClient.value.connect();
};

const normalizeWsMessage = (message: any): ChatMessage => ({
  id: message.id,
  sessionId: message.sessionId,
  senderId: message.senderId,
  senderName: message.senderName,
  senderAvatar: message.senderAvatar,
  senderType: message.senderType || (message.fromSelf ? 'org_admin' : 'user'),
  fromSelf: message.fromSelf,
  content: message.content,
  contentType: message.contentType || 'text',
  attachmentObjectName: message.attachmentObjectName || null,
  attachmentUrl: message.attachmentUrl || null,
  attachmentName: message.attachmentName || null,
  attachmentSize: message.attachmentSize || null,
  attachmentMimeType: message.attachmentMimeType || null,
  sendAt: message.sendAt
});

const isOutgoingMessage = (message: ChatMessage) => {
  return message.fromSelf === true || message.senderType === 'org_admin';
};

const senderLabel = (message: ChatMessage) => {
  if (isOutgoingMessage(message)) return '机构';
  return message.senderName || '用户';
};

const avatarText = (message: ChatMessage) => {
  return senderLabel(message).slice(0, 1);
};

const renderMessageContent = (message: ChatMessage) => {
  if (message.contentType === 'image') return message.content || message.attachmentName || '图片';
  if (message.contentType === 'video') return message.content || message.attachmentName || '视频';
  if (message.contentType === 'file') return message.content || message.attachmentName || '文件';
  return message.content || '';
};

const formatFileSize = (value: number | null | undefined) => {
  if (!value) return '';
  if (value < 1024 * 1024) return `${Math.max(1, Math.round(value / 1024))} KB`;
  return `${(value / 1024 / 1024).toFixed(1)} MB`;
};

const imagePreviewUrls = computed(() => {
  return messages.value
    .filter((message) => message.contentType === 'image' && message.attachmentUrl)
    .map((message) => message.attachmentUrl || '');
});

const imagePreviewIndex = (message: ChatMessage) => {
  return Math.max(0, imagePreviewUrls.value.indexOf(message.attachmentUrl || ''));
};

const openVideoPreview = (url: string | null | undefined) => {
  if (!url) return;
  videoPreviewUrl.value = url;
  videoPreviewVisible.value = true;
};

const normalizeWsSession = (value: any): ChatSession => ({
  sessionId: value.sessionId,
  userId: value.userId || 0,
  userName: value.userName || null,
  userAvatar: value.userAvatar || null,
  applicationId: value.applicationId ?? null,
  animalId: value.animalId,
  animalName: value.animalName,
  animalCoverUrl: value.animalCoverUrl,
  organizationId: value.organizationId,
  organizationName: value.organizationName,
  lastMessagePreview: value.lastMessagePreview,
  lastMessageAt: value.lastMessageAt,
  unreadCount: value.unreadCount,
  status: value.status ?? 1,
  createdAt: value.createdAt || ''
});

const waitForStableLayout = () => new Promise<void>((resolve) => {
  requestAnimationFrame(() => requestAnimationFrame(() => resolve()));
});

const scrollToBottom = async (behavior: ScrollBehavior = 'auto') => {
  await nextTick();
  await waitForStableLayout();
  const el = messageListRef.value;
  if (!el) return;
  el.scrollTo({ top: el.scrollHeight, behavior });
};

const scheduleScrollToBottom = (behavior: ScrollBehavior = 'auto') => {
  window.setTimeout(() => void scrollToBottom(behavior), 80);
  window.setTimeout(() => void scrollToBottom('auto'), 240);
};

const handleEnter = (event: KeyboardEvent) => {
  if (event.shiftKey) return;
  event.preventDefault();
  sendMessage();
};

const goBack = () => {
  if (window.history.length > 1) {
    router.back();
    return;
  }
  router.replace('/chats');
};

const goAnimalDetail = () => {
  if (!session.value?.animalId) return;
  router.push(`/animals/${session.value.animalId}`);
};

const goApplicationDetail = () => {
  if (!session.value?.applicationId || !session.value.organizationId) return;
  router.push(`/adoptions/${session.value.applicationId}?orgId=${session.value.organizationId}`);
};

const copyUserId = async () => {
  if (!session.value?.userId) return;
  await navigator.clipboard.writeText(String(session.value.userId)).catch(() => undefined);
  ElMessage.success('用户编号已复制');
};

const formatTime = (value: string | null | undefined) => {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value.replace('T', ' ').slice(5, 16);
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  });
};

onMounted(loadChat);
onBeforeUnmount(() => {
  socketClient.value?.disconnect();
});
</script>

<template>
  <div class="page-surface chat-detail-page">
    <header class="detail-topbar">
      <el-button circle @click="goBack"><ArrowLeft :size="17" /></el-button>
      <div class="detail-title">
        <h1>{{ session?.userName || '咨询用户' }}</h1>
        <p>{{ session?.animalName ? `咨询动物：${session.animalName}` : '机构咨询会话' }}</p>
      </div>
      <el-button plain @click="copyUserId">复制用户编号</el-button>
    </header>

    <section class="section-panel chat-shell">
      <aside class="session-aside">
        <div class="aside-cover">
          <img v-if="session?.animalCoverUrl" :src="session.animalCoverUrl" :alt="session.animalName || '动物'" />
          <span v-else>{{ (session?.animalName || '宠').slice(0, 1) }}</span>
        </div>
        <h2>{{ session?.animalName || '咨询动物' }}</h2>
        <p>{{ session?.organizationName || '当前机构' }}</p>
        <dl>
          <div>
            <dt>用户</dt>
            <dd>{{ session?.userName || `用户 #${session?.userId || '—'}` }}</dd>
          </div>
          <div>
            <dt>最后消息</dt>
            <dd>{{ formatTime(session?.lastMessageAt) || '暂无' }}</dd>
          </div>
        </dl>
        <div class="aside-actions">
          <el-button plain :disabled="!session?.animalId" @click="goAnimalDetail">查看动物</el-button>
          <el-button plain :disabled="!session?.applicationId" @click="goApplicationDetail">查看申请</el-button>
        </div>
      </aside>

      <main class="chat-main">
        <div ref="messageListRef" class="message-list">
          <div v-if="loading" class="message-loading">
            <LoaderCircle class="spin" :size="24" />
            正在读取聊天记录...
          </div>
          <div v-else-if="!messages.length" class="message-empty">
            暂无消息，可以向用户回复领养咨询。
          </div>
          <div v-else class="message-stack">
            <div
              v-for="message in messages"
              :key="message.id"
              class="message-row"
              :class="{ self: isOutgoingMessage(message) }"
            >
              <div v-if="!isOutgoingMessage(message)" class="message-avatar">
                <img v-if="message.senderAvatar" :src="message.senderAvatar" :alt="senderLabel(message)" />
                <span v-else>{{ avatarText(message) }}</span>
              </div>
              <div class="message-bubble-wrap">
                <div class="message-meta">
                  <span>{{ senderLabel(message) }}</span>
                  <span>{{ formatTime(message.sendAt) }}</span>
                </div>
                <div v-if="message.contentType === 'text'" class="message-bubble">{{ renderMessageContent(message) }}</div>
                <el-image
                  v-else-if="message.contentType === 'image'"
                  class="message-media"
                  :src="message.attachmentUrl || ''"
                  :alt="renderMessageContent(message)"
                  fit="cover"
                  :preview-src-list="imagePreviewUrls"
                  :initial-index="imagePreviewIndex(message)"
                  preview-teleported
                />
                <video
                  v-else-if="message.contentType === 'video'"
                  class="message-video"
                  :src="message.attachmentUrl || ''"
                  controls
                  playsinline
                  @click="openVideoPreview(message.attachmentUrl)"
                ></video>
                <a
                  v-else-if="message.contentType === 'file'"
                  class="message-file"
                  :href="message.attachmentUrl || undefined"
                  target="_blank"
                  rel="noreferrer"
                >
                  <FileText :size="30" />
                  <span>
                    <strong>{{ renderMessageContent(message) }}</strong>
                    <small>{{ formatFileSize(message.attachmentSize) || '点击查看文件' }}</small>
                  </span>
                </a>
                <div v-else class="message-bubble">{{ renderMessageContent(message) }}</div>
              </div>
              <div v-if="isOutgoingMessage(message)" class="message-avatar self-avatar">
                <span>机</span>
              </div>
            </div>
          </div>
        </div>

        <footer class="composer">
          <input ref="mediaInputRef" type="file" accept="image/*,video/*" hidden @change="handleMediaPicked" />
          <input ref="fileInputRef" type="file" accept=".pdf,.doc,.docx,.txt,image/*" hidden @change="handleFilePicked" />
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            resize="none"
            placeholder="输入回复内容"
            @keydown.enter="handleEnter"
          />
          <el-button :loading="uploading" :disabled="sending || uploading" @click="openMediaPicker">
            <ImageIcon :size="15" />
          </el-button>
          <el-button :disabled="sending || uploading" @click="openFilePicker">
            <Paperclip :size="15" />
          </el-button>
          <el-button type="primary" :loading="sending" :disabled="uploading || !inputText.trim()" @click="sendMessage">
            <Send :size="15" />
            发送
          </el-button>
        </footer>
      </main>
    </section>

    <el-dialog
      v-model="videoPreviewVisible"
      title="视频预览"
      width="85vw"
      destroy-on-close
      append-to-body
      class="video-preview-dialog"
      @closed="videoPreviewUrl = ''"
    >
      <video
        v-if="videoPreviewUrl"
        :src="videoPreviewUrl"
        controls
        autoplay
        playsinline
        style="width: 100%; max-height: 75vh; border-radius: 8px; background: #000; display: block"
      ></video>
    </el-dialog>
  </div>
</template>

<style scoped>
.chat-detail-page {
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.detail-topbar {
  display: flex;
  align-items: center;
  gap: 12px;
}
.detail-title {
  flex: 1;
}
.detail-title h1 {
  margin: 0;
  color: #111827;
  font-size: 22px;
}
.detail-title p {
  margin: 3px 0 0;
  color: #64748b;
}
.chat-shell {
  height: calc(100vh - 180px);
  min-height: 0;
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  overflow: hidden;
}
.session-aside {
  min-height: 0;
  overflow-y: auto;
  border-right: 1px solid #e5e9f2;
  padding: 18px;
  background: #f8fafc;
}
.aside-cover {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 8px;
  background: #e2e8f0;
  overflow: hidden;
  display: grid;
  place-items: center;
  color: #475569;
  font-size: 28px;
  font-weight: 800;
}
.aside-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.session-aside h2 {
  margin: 14px 0 4px;
  color: #111827;
  font-size: 18px;
}
.session-aside p {
  margin: 0;
  color: #64748b;
}
.session-aside dl {
  margin: 18px 0 0;
  display: grid;
  gap: 12px;
}
.aside-actions {
  margin-top: 18px;
  display: grid;
  gap: 10px;
}
.aside-actions :deep(.el-button) {
  width: 100%;
  margin-left: 0;
  justify-content: center;
}
.session-aside dt {
  color: #94a3b8;
  font-size: 12px;
}
.session-aside dd {
  margin: 4px 0 0;
  color: #1f2937;
}
.chat-main {
  min-height: 0;
  min-width: 0;
  display: grid;
  grid-template-rows: 1fr auto;
  background: #fff;
}
.message-list {
  min-height: 0;
  overflow-y: auto;
  padding: 20px;
}
.message-loading,
.message-empty {
  height: 100%;
  min-height: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #64748b;
  gap: 10px;
}
.spin {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.message-stack {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.message-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.message-row.self {
  justify-content: flex-end;
}
.message-avatar {
  flex: 0 0 auto;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #e2e8f0;
  overflow: hidden;
  display: grid;
  place-items: center;
  color: #475569;
  font-size: 13px;
  font-weight: 800;
}
.message-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.self-avatar {
  background: #dbeafe;
  color: #1d4ed8;
}
.message-bubble-wrap {
  max-width: min(640px, 76%);
}
.message-meta {
  display: flex;
  gap: 10px;
  margin-bottom: 5px;
  color: #94a3b8;
  font-size: 12px;
}
.message-row.self .message-meta {
  justify-content: flex-end;
}
.message-bubble {
  border-radius: 8px;
  border-top-left-radius: 2px;
  background: #f1f5f9;
  color: #1f2937;
  padding: 10px 12px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.message-row.self .message-bubble {
  border-top-left-radius: 8px;
  border-top-right-radius: 2px;
  background: #2563eb;
  color: #fff;
}
.message-row:not(.self) .message-bubble {
  border: 1px solid #e5e9f2;
}
.message-media {
  display: block;
  width: min(360px, 100%);
  max-height: 260px;
  border-radius: 8px;
  overflow: hidden;
  background: #f1f5f9;
  cursor: pointer;
}
.message-media :deep(.el-image__inner) {
  display: block;
  width: 100%;
  max-height: 260px;
  object-fit: cover;
}
.message-video {
  display: block;
  max-width: min(420px, 100%);
  max-height: 280px;
  border-radius: 8px;
  background: #000;
}
.message-file {
  display: flex;
  align-items: center;
  gap: 10px;
  width: min(340px, 100%);
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  color: #1f2937;
  padding: 12px;
  text-decoration: none;
}
.message-file svg {
  flex: 0 0 auto;
  color: #2563eb;
}
.message-file span {
  min-width: 0;
}
.message-file strong,
.message-file small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.message-file small {
  margin-top: 3px;
  color: #64748b;
}
.composer {
  border-top: 1px solid #e5e9f2;
  padding: 14px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto auto;
  align-items: end;
  gap: 12px;
}
.video-preview-dialog :deep(.el-dialog__body) {
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
