<script setup lang="ts">
import { ArrowLeft, FileText, Image as ImageIcon, LoaderCircle, Paperclip, Send, ShieldCheck } from 'lucide-vue-next';
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  getChatMessagesPageApi,
  getChatSessionDetailApi,
  markChatSessionReadApi,
  sendChatMessageApi
} from '@/api/chat';
import { uploadFileApi, type UploadModule } from '@/api/file';
import { useToast } from '@/composables/useToast';
import { useMediaPreview, type PreviewMediaItem } from '@/composables/useMediaPreview';
import { useUserStore } from '@/stores/user';
import type { ChatMessage, ChatMessageSendPayload, ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const { showToast } = useToast();
const { openMediaPreview } = useMediaPreview();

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

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=300&q=80';

const sessionId = () => Number(route.params.sessionId);

const loadChat = async () => {
  const id = sessionId();
  if (!Number.isFinite(id)) {
    router.replace('/message');
    return;
  }

  let shouldScroll = false;
  try {
    loading.value = true;
    const [detailRes, messagesRes] = await Promise.all([
      getChatSessionDetailApi(id),
      getChatMessagesPageApi(id, { pageNo: 1, pageSize: 30 })
    ]);
    if (detailRes.code === 0 && detailRes.data) {
      session.value = detailRes.data;
    }
    if (messagesRes.code === 0 && messagesRes.data) {
      messages.value = messagesRes.data.records || [];
    }
    await markChatSessionReadApi(id).catch(() => undefined);
    connectSocket();
    shouldScroll = true;
  } finally {
    loading.value = false;
  }

  if (shouldScroll) {
    await scrollToBottom();
    scheduleScrollToBottom();
  }
};

const sendMessage = async () => {
  const id = sessionId();
  const content = inputText.value.trim();
  if (!content || sending.value || !Number.isFinite(id)) return;

  await sendChatPayload({ contentType: 'text', content });
};

const sendChatPayload = async (payload: ChatMessageSendPayload) => {
  const id = sessionId();
  if (sending.value || !Number.isFinite(id)) return;

  try {
    sending.value = true;
    if (socketClient.value?.sendMessage(id, payload)) {
      inputText.value = '';
      scrollToBottom('smooth');
      scheduleScrollToBottom('smooth');
      return;
    }
    const res = await sendChatMessageApi(id, payload);
    if (res.code === 0 && res.data) {
      appendMessage(res.data);
      inputText.value = '';
      socketClient.value?.markRead(id) || await markChatSessionReadApi(id).catch(() => undefined);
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
  const module: UploadModule = contentType === 'video' ? 'CHAT_VIDEO' : 'CHAT_IMAGE';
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
  module: UploadModule,
  contentType: 'image' | 'file' | 'video'
) => {
  if (uploading.value || sending.value) return;
  uploading.value = true;
  try {
    const res = await uploadFileApi(file, module, file.name);
    if (res.code !== 0 || !res.data?.objectName) {
      showToast({ message: res.msg || '附件上传失败', type: 'error' });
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

const normalizeWsMessage = (message: any): ChatMessage => ({
  id: message.id,
  sessionId: message.sessionId,
  senderId: message.senderId,
  senderName: message.senderName,
  senderAvatar: message.senderAvatar,
  senderType: message.senderType || (message.fromSelf ? 'user' : 'org_admin'),
  fromSelf: message.fromSelf,
  contentType: message.contentType || 'text',
  content: message.content,
  attachmentObjectName: message.attachmentObjectName || null,
  attachmentUrl: message.attachmentUrl || null,
  attachmentName: message.attachmentName || null,
  attachmentSize: message.attachmentSize || null,
  attachmentMimeType: message.attachmentMimeType || null,
  sendAt: message.sendAt
});

const isOutgoingMessage = (message: ChatMessage) => {
  return message.fromSelf === true || message.senderType === 'user';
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

const chatPreviewItems = () => {
  return messages.value
    .filter((message) => (message.contentType === 'image' || message.contentType === 'video') && message.attachmentUrl)
    .map<PreviewMediaItem>((message) => ({
      type: message.contentType === 'video' ? 'video' : 'image',
      url: message.attachmentUrl || '',
      title: renderMessageContent(message)
    }));
};

const openMessageMediaPreview = (message: ChatMessage) => {
  if (!message.attachmentUrl || (message.contentType !== 'image' && message.contentType !== 'video')) return;
  const items = chatPreviewItems();
  const index = items.findIndex((item) => item.url === message.attachmentUrl);
  openMediaPreview(items, index >= 0 ? index : 0);
};

const connectSocket = () => {
  if (socketClient.value || !userStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: userStore.accessToken,
    tokenName: userStore.tokenName,
    tokenPrefix: userStore.tokenPrefix,
    scope: 'app',
    onMessage: async (event) => {
      if (Number(event?.sessionId) !== sessionId() || !event?.message) return;
      const message = normalizeWsMessage(event.message);
      await appendMessage(message);
      if (!isOutgoingMessage(message)) {
        socketClient.value?.markRead(sessionId()) || await markChatSessionReadApi(sessionId()).catch(() => undefined);
      }
    },
    onSession: (event) => {
      if (Number(event?.sessionId) === sessionId() && event?.session) {
        session.value = event.session;
      }
    }
  });
  socketClient.value.connect();
};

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

const goBack = () => {
  if (window.history.length > 1) {
    router.back();
    return;
  }
  router.replace('/message');
};

const openAnimal = () => {
  if (session.value?.animalId) {
    router.push(`/animals/${session.value.animalId}`);
  }
};

const formatMessageTime = (value: string | null | undefined) => {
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

const handleEnter = (event: KeyboardEvent) => {
  if (event.shiftKey) return;
  event.preventDefault();
  sendMessage();
};

onMounted(loadChat);
onBeforeUnmount(() => {
  socketClient.value?.disconnect();
});
</script>

<template>
  <div class="h-screen overflow-hidden bg-[#f8f9fa] text-[#1c1c19] font-sans flex flex-col max-w-md mx-auto">
    <header class="sticky top-0 z-30 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="h-14 px-4 flex items-center gap-3">
        <button type="button" class="w-10 h-10 rounded-full bg-stone-100 flex items-center justify-center active:scale-95" @click="goBack">
          <ArrowLeft class="w-5 h-5" />
        </button>
        <div class="min-w-0 flex-1">
          <h1 class="text-[17px] font-extrabold truncate">{{ session?.peerName || session?.organizationName || '咨询会话' }}</h1>
          <p class="mt-0.5 text-xs text-stone-400 truncate">{{ session?.animalName ? `关于 ${session.animalName}` : '机构咨询' }}</p>
        </div>
      </div>
    </header>

    <main ref="messageListRef" class="min-h-0 flex-1 overflow-y-auto px-4 pt-4 pb-28">
      <div v-if="loading" class="py-24 flex flex-col items-center justify-center text-stone-400 text-sm">
        <LoaderCircle class="w-6 h-6 animate-spin mb-3" />
        正在读取聊天记录...
      </div>

      <template v-else>
        <button
          v-if="session?.animalId"
          type="button"
          class="mb-5 w-full rounded-3xl bg-white p-3 text-left flex items-center gap-3 shadow-[0_8px_24px_-20px_rgba(0,0,0,0.45)] active:scale-[0.99]"
          @click="openAnimal"
        >
          <img :src="session.animalCoverUrl || fallbackCover" :alt="session.animalName || '咨询宠物'" class="w-14 h-14 rounded-2xl object-cover bg-stone-100" />
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-1.5 text-[#56642b] text-xs font-bold">
              <ShieldCheck class="w-3.5 h-3.5" />
              机构咨询
            </div>
            <h2 class="mt-1 text-[15px] font-extrabold truncate">{{ session.animalName || '宠物详情' }}</h2>
            <p class="mt-1 text-xs text-stone-400 truncate">{{ session.organizationName || '救助机构' }}</p>
          </div>
        </button>

        <div v-if="!messages.length" class="py-16 text-center text-sm text-stone-400">
          还没有消息，可以先向机构说明你想了解的问题。
        </div>

        <div v-else class="space-y-4">
          <div
            v-for="message in messages"
            :key="message.id"
            class="flex"
            :class="isOutgoingMessage(message) ? 'justify-end' : 'justify-start'"
          >
            <div class="max-w-[78%]">
              <div class="mb-1 flex items-center gap-2 text-[11px] text-stone-400" :class="isOutgoingMessage(message) ? 'justify-end' : 'justify-start'">
                <span>{{ isOutgoingMessage(message) ? '我' : message.senderName || '机构' }}</span>
                <span>{{ formatMessageTime(message.sendAt) }}</span>
              </div>
              <div
                v-if="message.contentType === 'text'"
                class="rounded-3xl px-4 py-3 text-[14px] leading-6 whitespace-pre-wrap break-words"
                :class="isOutgoingMessage(message) ? 'bg-[#94492c] text-white rounded-br-md' : 'bg-white text-[#1c1c19] rounded-bl-md'"
              >
                {{ renderMessageContent(message) }}
              </div>
              <button
                v-else-if="message.contentType === 'image'"
                type="button"
                class="block overflow-hidden rounded-3xl bg-white shadow-[0_8px_24px_-20px_rgba(0,0,0,0.45)]"
                :class="isOutgoingMessage(message) ? 'rounded-br-md' : 'rounded-bl-md'"
                @click="openMessageMediaPreview(message)"
              >
                <img :src="message.attachmentUrl || ''" :alt="renderMessageContent(message)" class="max-h-64 max-w-full object-cover" />
              </button>
              <video
                v-else-if="message.contentType === 'video'"
                :src="message.attachmentUrl || ''"
                controls
                playsinline
                class="max-h-64 max-w-full rounded-3xl bg-black"
                :class="isOutgoingMessage(message) ? 'rounded-br-md' : 'rounded-bl-md'"
                @click="openMessageMediaPreview(message)"
              ></video>
              <a
                v-else-if="message.contentType === 'file'"
                :href="message.attachmentUrl || undefined"
                target="_blank"
                rel="noreferrer"
                class="flex min-w-0 items-center gap-3 rounded-3xl bg-white px-4 py-3 text-left text-[#1c1c19] shadow-[0_8px_24px_-20px_rgba(0,0,0,0.45)]"
                :class="isOutgoingMessage(message) ? 'rounded-br-md' : 'rounded-bl-md'"
              >
                <FileText class="h-8 w-8 shrink-0 text-[#94492c]" />
                <span class="min-w-0">
                  <span class="block max-w-48 truncate text-sm font-bold">{{ renderMessageContent(message) }}</span>
                  <span class="mt-0.5 block text-xs text-stone-400">{{ formatFileSize(message.attachmentSize) || '点击查看文件' }}</span>
                </span>
              </a>
              <div
                v-else
                class="rounded-3xl px-4 py-3 text-[14px] leading-6 whitespace-pre-wrap break-words"
                :class="isOutgoingMessage(message) ? 'bg-[#94492c] text-white rounded-br-md' : 'bg-white text-[#1c1c19] rounded-bl-md'"
              >
                {{ renderMessageContent(message) }}
              </div>
            </div>
          </div>
        </div>
      </template>
    </main>

    <footer class="fixed left-1/2 -translate-x-1/2 bottom-0 z-40 w-full max-w-md bg-white/95 backdrop-blur border-t border-stone-100 px-4 pt-3 pb-[calc(env(safe-area-inset-bottom)+12px)]">
      <input ref="mediaInputRef" class="hidden" type="file" accept="image/*,video/*" @change="handleMediaPicked">
      <input ref="fileInputRef" class="hidden" type="file" accept=".pdf,.doc,.docx,.txt,image/*" @change="handleFilePicked">
      <div class="flex items-end gap-2">
        <button
          type="button"
          class="w-10 h-11 rounded-2xl bg-stone-50 text-stone-500 flex items-center justify-center active:scale-95 disabled:text-stone-300"
          :disabled="uploading || sending"
          aria-label="发送图片或视频"
          @click="openMediaPicker"
        >
          <LoaderCircle v-if="uploading" class="w-5 h-5 animate-spin" />
          <ImageIcon v-else class="w-5 h-5" />
        </button>
        <button
          type="button"
          class="w-10 h-11 rounded-2xl bg-stone-50 text-stone-500 flex items-center justify-center active:scale-95 disabled:text-stone-300"
          :disabled="uploading || sending"
          aria-label="发送文件"
          @click="openFilePicker"
        >
          <Paperclip class="w-5 h-5" />
        </button>
        <textarea
          v-model="inputText"
          rows="1"
          maxlength="500"
          class="min-h-11 max-h-28 flex-1 resize-none rounded-2xl bg-stone-50 border border-stone-100 px-3 py-3 text-sm leading-5 outline-none focus:border-[#94492c]/40"
          placeholder="输入想咨询的问题"
          @keydown.enter="handleEnter"
        ></textarea>
        <button
          type="button"
          class="w-12 h-11 rounded-2xl bg-[#94492c] text-white flex items-center justify-center active:scale-95 disabled:bg-stone-300"
          :disabled="sending || uploading || !inputText.trim()"
          @click="sendMessage"
        >
          <LoaderCircle v-if="sending" class="w-5 h-5 animate-spin" />
          <Send v-else class="w-5 h-5" />
        </button>
      </div>
    </footer>
  </div>
</template>
