<script setup lang="ts">
import { ChevronRight, LoaderCircle, MessageCircle, RefreshCw, X } from 'lucide-vue-next';
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getChatSessionsPageApi } from '@/api/chat';
import { useUserStore } from '@/stores/user';
import type { ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';

defineOptions({ name: 'MessageView' });

const router = useRouter();
const userStore = useUserStore();
const loading = ref(false);
const sessions = ref<ChatSession[]>([]);
const socketClient = ref<ChatSocketClient | null>(null);
const newMessageNotice = ref<ChatSession | null>(null);
let noticeTimer: number | undefined;

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=300&q=80';

const loadSessions = async () => {
  try {
    loading.value = true;
    const res = await getChatSessionsPageApi({ pageNo: 1, pageSize: 30 });
    if (res.code === 0 && res.data) {
      sessions.value = res.data.records || [];
    }
  } finally {
    loading.value = false;
  }
};

const totalUnreadCount = computed(() => {
  return sessions.value.reduce((total, session) => total + Number(session.unreadCount || 0), 0);
});

const openSession = (session: ChatSession) => {
  if (!session.sessionId) return;
  router.push(`/message/${session.sessionId}`);
};

const openNoticeSession = () => {
  if (!newMessageNotice.value) return;
  const session = newMessageNotice.value;
  dismissNotice();
  openSession(session);
};

const dismissNotice = () => {
  newMessageNotice.value = null;
  if (noticeTimer) {
    window.clearTimeout(noticeTimer);
    noticeTimer = undefined;
  }
};

const showNewMessageNotice = (session: ChatSession) => {
  newMessageNotice.value = session;
  if (noticeTimer) window.clearTimeout(noticeTimer);
  noticeTimer = window.setTimeout(() => {
    newMessageNotice.value = null;
    noticeTimer = undefined;
  }, 5000);
};

const normalizeWsSession = (value: any): ChatSession => ({
  sessionId: value.sessionId,
  businessType: value.businessType || null,
  sessionName: value.sessionName || null,
  animalId: value.animalId ?? null,
  animalName: value.animalName || null,
  animalCoverUrl: value.animalCoverUrl || null,
  organizationId: value.organizationId ?? null,
  organizationName: value.organizationName || null,
  peerName: value.peerName || value.organizationName || null,
  lastMessagePreview: value.lastMessagePreview || null,
  lastMessageAt: value.lastMessageAt || null,
  unreadCount: Number(value.unreadCount || 0)
});

const upsertSession = (session: ChatSession) => {
  const items = [...sessions.value];
  const index = items.findIndex((item) => item.sessionId === session.sessionId);
  const previous = index >= 0 ? items[index] : null;
  if (index >= 0) {
    items.splice(index, 1);
  }
  sessions.value = [session, ...items];
  const unreadIncreased = Number(session.unreadCount || 0) > Number(previous?.unreadCount || 0);
  if (unreadIncreased) {
    showNewMessageNotice(session);
  }
};

const connectSocket = () => {
  if (socketClient.value || !userStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: userStore.accessToken,
    tokenName: userStore.tokenName,
    tokenPrefix: userStore.tokenPrefix,
    scope: 'app',
    onSession: (event) => {
      if (event?.session) {
        upsertSession(normalizeWsSession(event.session));
      }
    }
  });
  socketClient.value.connect();
};

const formatTime = (value: string | null | undefined) => {
  if (!value) return '暂无消息';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value.replace('T', ' ').slice(0, 16);
  const now = new Date();
  const sameDay = date.toDateString() === now.toDateString();
  if (sameDay) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false });
  }
  return `${date.getMonth() + 1}-${date.getDate()} ${date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })}`;
};

onMounted(() => {
  loadSessions();
  connectSocket();
});

onBeforeUnmount(() => {
  socketClient.value?.disconnect();
  if (noticeTimer) window.clearTimeout(noticeTimer);
});
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-24">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center justify-between h-14 px-4">
        <div class="flex items-center gap-2">
          <h1 class="text-[20px] font-bold text-[#1c1c19]">消息互动</h1>
          <span
            v-if="totalUnreadCount"
            class="h-6 min-w-6 rounded-full bg-[#94492c] px-2 text-[11px] font-black leading-6 text-white"
          >
            未读 {{ totalUnreadCount > 99 ? '99+' : totalUnreadCount }}
          </span>
        </div>
        <button
          type="button"
          class="w-9 h-9 rounded-full bg-stone-100 text-stone-500 flex items-center justify-center active:scale-95 disabled:opacity-60"
          :disabled="loading"
          @click="loadSessions"
        >
          <LoaderCircle v-if="loading" class="w-4 h-4 animate-spin" />
          <RefreshCw v-else class="w-4 h-4" />
        </button>
      </div>
    </header>

    <Transition name="notice-slide">
      <div
        v-if="newMessageNotice"
        class="fixed left-1/2 top-[calc(env(safe-area-inset-top)+116px)] z-[60] w-[calc(100%-32px)] max-w-md -translate-x-1/2"
      >
        <div class="w-full rounded-2xl border border-[#94492c]/15 bg-white/95 p-3 text-left shadow-[0_18px_45px_-26px_rgba(40,31,24,0.55)] backdrop-blur">
          <div class="flex items-center gap-3">
            <button type="button" class="min-w-0 flex flex-1 items-center gap-3 text-left" @click="openNoticeSession">
              <div class="relative shrink-0">
                <img
                  :src="newMessageNotice.animalCoverUrl || fallbackCover"
                  :alt="newMessageNotice.animalName || '咨询宠物'"
                  class="w-11 h-11 rounded-2xl object-cover bg-stone-100"
                />
                <span class="absolute -right-1 -top-1 w-3 h-3 rounded-full bg-[#94492c] ring-2 ring-white"></span>
              </div>
              <div class="min-w-0 flex-1">
                <div class="flex items-center justify-between gap-2">
                  <strong class="truncate text-sm text-[#1c1c19]">{{ newMessageNotice.peerName || newMessageNotice.organizationName || '救助机构' }}</strong>
                  <span class="text-[11px] text-[#94492c] font-black">新消息</span>
                </div>
                <p class="mt-1 truncate text-xs text-stone-500">{{ newMessageNotice.lastMessagePreview || '有一条新的咨询消息' }}</p>
              </div>
            </button>
            <button
              type="button"
              class="w-8 h-8 rounded-full bg-stone-100 text-stone-400 flex items-center justify-center"
              @click="dismissNotice"
            >
              <X class="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>
    </Transition>

    <main class="px-4 mt-4">
      <section class="space-y-3">
        <div v-if="loading && !sessions.length" class="py-20 flex flex-col items-center justify-center text-stone-400 text-sm">
          <LoaderCircle class="w-6 h-6 animate-spin mb-3" />
          正在读取咨询消息...
        </div>

        <div v-else-if="!sessions.length" class="rounded-3xl bg-white p-8 text-center">
          <div class="mx-auto mb-4 w-14 h-14 rounded-full bg-[#94492c]/10 text-[#94492c] flex items-center justify-center">
            <MessageCircle class="w-7 h-7" />
          </div>
          <h2 class="text-[17px] font-extrabold">还没有咨询消息</h2>
          <p class="mt-2 text-sm leading-6 text-stone-400">
            在宠物详情页点击“咨询”，可以向救助机构了解更多情况。
          </p>
        </div>

        <button
          v-for="session in sessions"
          :key="session.sessionId"
          type="button"
          class="w-full rounded-3xl bg-white p-4 text-left active:scale-[0.99] transition-transform shadow-[0_8px_24px_-20px_rgba(0,0,0,0.45)]"
          @click="openSession(session)"
        >
          <div class="flex gap-3">
            <img
              :src="session.animalCoverUrl || fallbackCover"
              :alt="session.animalName || '咨询宠物'"
              class="w-14 h-14 rounded-2xl object-cover bg-stone-100 shrink-0"
            />
            <div class="min-w-0 flex-1">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h2 class="text-[15px] font-extrabold truncate" :class="session.unreadCount ? 'text-[#1c1c19]' : 'text-stone-700'">
                    {{ session.peerName || session.organizationName || '救助机构' }}
                  </h2>
                  <p class="mt-1 text-xs text-stone-400 truncate">
                    {{ session.animalName ? `关于 ${session.animalName}` : session.sessionName || '咨询会话' }}
                  </p>
                </div>
                <span class="shrink-0 text-[11px] text-stone-400">{{ formatTime(session.lastMessageAt) }}</span>
              </div>
              <div class="mt-3 flex items-center gap-2">
                <p class="min-w-0 flex-1 text-[13px] truncate" :class="session.unreadCount ? 'font-bold text-[#1c1c19]' : 'text-stone-500'">
                  {{ session.lastMessagePreview || '还没有消息，开始咨询吧' }}
                </p>
                <span
                  v-if="session.unreadCount"
                  class="min-w-5 h-5 px-1.5 rounded-full bg-[#94492c] text-white text-[11px] font-black flex items-center justify-center"
                >
                  {{ session.unreadCount > 99 ? '99+' : session.unreadCount }}
                </span>
                <ChevronRight class="w-4 h-4 text-stone-300 shrink-0" />
              </div>
            </div>
          </div>
        </button>
      </section>
    </main>
  </div>
</template>

<style scoped>
.notice-slide-enter-active,
.notice-slide-leave-active {
  transition: opacity .18s ease, transform .18s ease;
}
.notice-slide-enter-from,
.notice-slide-leave-to {
  opacity: 0;
  transform: translate(-50%, -10px);
}
</style>
