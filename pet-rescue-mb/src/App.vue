<script setup lang="ts">
import { MessageSquare, X } from 'lucide-vue-next';
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getChatUnreadCountApi } from '@/api/chat';
import MediaPreview from './components/MediaPreview.vue';
import Toast from './components/Toast.vue';
import { useChatStore } from '@/stores/chat';
import { useUserStore } from '@/stores/user';
import type { ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';
defineOptions({ name: 'App' });

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const chatStore = useChatStore();
const socketClient = ref<ChatSocketClient | null>(null);
const newMessageNotice = ref<ChatSession | null>(null);
let noticeTimer: number | undefined;

const isMessageRoute = computed(() => route.path.startsWith('/message'));
const shouldShowMessageFab = computed(() => Boolean(userStore.isLoggedIn && chatStore.unreadCount && !isMessageRoute.value));

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=300&q=80';

const loadUnreadCount = async () => {
  if (!userStore.isLoggedIn) {
    chatStore.clearUnreadCount();
    return;
  }
  const res = await getChatUnreadCountApi().catch(() => null);
  if (res?.code === 0) {
    chatStore.setUnreadCount(res.data || 0);
  }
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

const dismissNotice = () => {
  newMessageNotice.value = null;
  if (noticeTimer) {
    window.clearTimeout(noticeTimer);
    noticeTimer = undefined;
  }
};

const showNewMessageNotice = (session: ChatSession) => {
  if (isMessageRoute.value || Number(session.unreadCount || 0) <= 0) return;
  newMessageNotice.value = session;
  if (noticeTimer) window.clearTimeout(noticeTimer);
  noticeTimer = window.setTimeout(() => {
    newMessageNotice.value = null;
    noticeTimer = undefined;
  }, 5000);
};

const openNoticeSession = () => {
  if (!newMessageNotice.value?.sessionId) return;
  const sessionId = newMessageNotice.value.sessionId;
  dismissNotice();
  router.push(`/message/${sessionId}`);
};

const openMessageCenter = () => {
  dismissNotice();
  router.push('/message');
};

const connectChatSocket = () => {
  if (socketClient.value || !userStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: userStore.accessToken,
    tokenName: userStore.tokenName,
    tokenPrefix: userStore.tokenPrefix,
    scope: 'app',
    onSession: (event) => {
      const session = event?.session ? normalizeWsSession(event.session) : null;
      void loadUnreadCount();
      if (session) {
        showNewMessageNotice(session);
      }
    }
  });
  socketClient.value.connect();
};

const resetChatSocket = () => {
  dismissNotice();
  socketClient.value?.disconnect();
  socketClient.value = null;
};

onMounted(() => {
  void loadUnreadCount();
  connectChatSocket();
});

onBeforeUnmount(resetChatSocket);

watch(
  () => userStore.accessToken,
  () => {
    resetChatSocket();
    void loadUnreadCount();
    connectChatSocket();
  }
);

watch(
  () => route.path,
  () => {
    if (isMessageRoute.value) {
      dismissNotice();
    }
  }
);
</script>

<template>
  <router-view v-slot="{ Component }">
    <KeepAlive include="DefaultLayout">
      <component :is="Component" />
    </KeepAlive>
  </router-view>
  <!-- 全局媒体预览组件，业务页面只需要通过 useMediaPreview 打开 -->
  <MediaPreview />
  <!-- 全局提示组件 -->
  <Toast />

  <Transition name="global-message-slide">
    <div
      v-if="newMessageNotice"
      class="global-message-notice"
    >
      <button type="button" class="global-message-notice__main" @click="openNoticeSession">
        <img
          :src="newMessageNotice.animalCoverUrl || fallbackCover"
          :alt="newMessageNotice.animalName || '咨询宠物'"
        />
        <span>
          <strong>{{ newMessageNotice.peerName || newMessageNotice.organizationName || '救助机构' }}</strong>
          <small>{{ newMessageNotice.lastMessagePreview || '有一条新的咨询消息' }}</small>
        </span>
      </button>
      <button type="button" class="global-message-notice__close" aria-label="关闭新消息提示" @click="dismissNotice">
        <X class="w-4 h-4" />
      </button>
    </div>
  </Transition>

  <button
    v-if="shouldShowMessageFab"
    type="button"
    class="global-message-fab"
    aria-label="查看未读消息"
    @click="openMessageCenter"
  >
    <MessageSquare class="w-5 h-5" />
    <span>{{ chatStore.unreadCount > 99 ? '99+' : chatStore.unreadCount }}</span>
  </button>
</template>

<style>
/* 全局样式移入 index.css 或在此保留基础配置 */
@import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap');

:root {
  font-family: 'Plus Jakarta Sans', sans-serif;
}

body {
  margin: 0;
  padding: 0;
  background-color: #f8f9fa;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

/* 移动端点击高亮消除 */
* {
  -webkit-tap-highlight-color: transparent;
}

.global-message-notice {
  position: fixed;
  left: 50%;
  top: calc(env(safe-area-inset-top) + 14px);
  z-index: 990;
  display: flex;
  width: calc(100% - 32px);
  max-width: 430px;
  transform: translateX(-50%);
  align-items: center;
  gap: 8px;
  border: 1px solid rgba(148, 73, 44, 0.16);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.96);
  padding: 10px;
  box-shadow: 0 18px 45px -28px rgba(40, 31, 24, 0.58);
  backdrop-filter: blur(16px);
}

.global-message-notice__main {
  min-width: 0;
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  border: 0;
  background: transparent;
  padding: 0;
  text-align: left;
}

.global-message-notice__main img {
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  border-radius: 14px;
  object-fit: cover;
  background: #f5f5f4;
}

.global-message-notice__main span {
  min-width: 0;
}

.global-message-notice__main strong,
.global-message-notice__main small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.global-message-notice__main strong {
  color: #1c1c19;
  font-size: 14px;
  line-height: 20px;
}

.global-message-notice__main small {
  margin-top: 2px;
  color: #78716c;
  font-size: 12px;
}

.global-message-notice__close {
  width: 32px;
  height: 32px;
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  border: 0;
  border-radius: 999px;
  background: #f5f5f4;
  color: #78716c;
}

.global-message-fab {
  position: fixed;
  right: 18px;
  bottom: calc(env(safe-area-inset-bottom) + 22px);
  z-index: 960;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-width: 54px;
  height: 46px;
  border: 0;
  border-radius: 999px;
  background: #94492c;
  color: #fff;
  padding: 0 14px;
  box-shadow: 0 16px 36px -18px rgba(148, 73, 44, 0.65);
}

.global-message-fab span {
  min-width: 20px;
  height: 20px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
  font-size: 11px;
  font-weight: 800;
  line-height: 20px;
  text-align: center;
}

.global-message-slide-enter-active,
.global-message-slide-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.global-message-slide-enter-from,
.global-message-slide-leave-to {
  opacity: 0;
  transform: translate(-50%, -10px);
}
</style>
