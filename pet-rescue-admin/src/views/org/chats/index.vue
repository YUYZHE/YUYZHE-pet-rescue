<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRouter } from 'vue-router';
import { LoaderCircle, MessageSquareText, RefreshCw, Search } from 'lucide-vue-next';
import { ElNotification } from 'element-plus';
import { getChatSessionPageApi } from '@/api/chat';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { useAuthStore } from '@/stores/auth';
import type { PageResult } from '@/types/api';
import type { ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const list = shallowRef<ChatSession[]>([]);
const total = ref(0);
const keyword = ref('');
const socketClient = ref<ChatSocketClient | null>(null);
let newMessageNotice: ReturnType<typeof ElNotification> | null = null;

const query = reactive({
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  organizationId: authStore.currentOrganizationId || 0,
  status: 1 as number | undefined
});

const filteredList = computed(() => {
  const text = keyword.value.trim().toLowerCase();
  if (!text) return list.value;
  return list.value.filter((item) => {
    return [item.userName, item.animalName, item.lastMessagePreview]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(text));
  });
});

const fetchList = async () => {
  if (!query.organizationId) return;
  loading.value = true;
  try {
    const res = await getChatSessionPageApi(query);
    const page = res.data as unknown as PageResult<ChatSession>;
    list.value = page.records || [];
    total.value = page.total || 0;
  } finally {
    loading.value = false;
  }
};

const openSession = (row: ChatSession) => {
  router.push(`/chats/${row.sessionId}?orgId=${row.organizationId}`);
};

const formatTime = (value: string | null | undefined) => {
  if (!value) return '暂无消息';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value.replace('T', ' ').slice(0, 16);
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  });
};

const upsertSession = (session: ChatSession) => {
  if (session.organizationId !== query.organizationId) return;
  const items = [...list.value];
  const index = items.findIndex((item) => item.sessionId === session.sessionId);
  const previousUnreadCount = index >= 0 ? Number(items[index].unreadCount || 0) : 0;
  const nextUnreadCount = Number(session.unreadCount || 0);
  if (index >= 0) {
    items.splice(index, 1);
  }
  list.value = [session, ...items];
  if (nextUnreadCount > previousUnreadCount) {
    showNewMessageNotice(session);
  }
};

const showNewMessageNotice = (session: ChatSession) => {
  newMessageNotice?.close();
  newMessageNotice = ElNotification({
    title: '新的咨询消息',
    message: `${session.userName || `用户 #${session.userId}`}：${session.lastMessagePreview || '发来一条新消息'}`,
    type: 'info',
    duration: 5000,
    position: 'top-right',
    onClick: () => {
      newMessageNotice?.close();
      openSession(session);
    },
    onClose: () => {
      newMessageNotice = null;
    }
  });
};

const connectSocket = () => {
  if (socketClient.value || !authStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: authStore.accessToken,
    tokenName: authStore.tokenName,
    tokenPrefix: authStore.tokenPrefix,
    scope: 'org',
    onSession: (event) => {
      if (event?.session) upsertSession(normalizeWsSession(event.session));
    }
  });
  socketClient.value.connect();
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

onMounted(() => {
  fetchList();
  connectSocket();
});
onBeforeUnmount(() => {
  newMessageNotice?.close();
  socketClient.value?.disconnect();
});
</script>

<template>
  <div class="page-surface chat-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Consultation</p>
        <h1>咨询会话</h1>
        <p>处理用户围绕待领养动物发起的机构咨询。</p>
      </div>
      <div class="page-heading__meta">
        <span>当前会话</span>
        <strong>{{ total }}</strong>
      </div>
    </header>

    <section class="section-panel chat-panel">
      <div class="chat-toolbar">
        <div class="table-toolbar__left">
          <el-input v-model="keyword" clearable class="keyword-input" placeholder="搜索申请人 / 动物 / 消息">
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-segmented
            v-model="query.status"
            :options="[
              { label: '进行中', value: 1 },
              { label: '已关闭', value: 0 }
            ]"
            @change="fetchList"
          />
        </div>
        <el-button :loading="loading" @click="fetchList">
          <RefreshCw :size="15" />
          刷新
        </el-button>
      </div>

      <div v-if="loading && !list.length" class="loading-state">
        <LoaderCircle class="spin" :size="22" />
        正在读取会话...
      </div>
      <div v-else-if="!filteredList.length" class="empty-state">
        <MessageSquareText :size="34" />
        <strong>暂无咨询会话</strong>
        <span>用户从 App 动物详情页发起咨询后，会显示在这里。</span>
      </div>
      <div v-else class="session-list">
        <button
          v-for="item in filteredList"
          :key="item.sessionId"
          type="button"
          class="session-row"
          @click="openSession(item)"
        >
          <div class="session-avatar">
            <img v-if="item.userAvatar || item.animalCoverUrl" :src="item.userAvatar || item.animalCoverUrl || ''" :alt="item.userName || '用户'" />
            <span v-else>{{ (item.userName || '用').slice(0, 1) }}</span>
          </div>
          <div class="session-main">
            <div class="session-line">
              <strong>{{ item.userName || `用户 #${item.userId}` }}</strong>
              <span>{{ formatTime(item.lastMessageAt) }}</span>
            </div>
            <div class="session-subline">
              <span>{{ item.animalName ? `咨询动物：${item.animalName}` : '普通咨询' }}</span>
              <el-badge v-if="item.unreadCount" :value="item.unreadCount > 99 ? '99+' : item.unreadCount" />
            </div>
            <p>{{ item.lastMessagePreview || '暂无消息内容' }}</p>
          </div>
        </button>
      </div>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          :total="total"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
}
.page-heading__eyebrow {
  margin: 0 0 4px;
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: .04em;
}
.page-heading h1 {
  margin: 0;
  font-size: 26px;
  line-height: 34px;
}
.page-heading p {
  margin: 4px 0 0;
  color: #64748b;
}
.page-heading__meta {
  min-width: 112px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  padding: 10px 14px;
  text-align: right;
}
.page-heading__meta span {
  display: block;
  color: #64748b;
  font-size: 12px;
}
.page-heading__meta strong {
  color: #111827;
  font-size: 24px;
}
.chat-panel {
  min-height: 560px;
  padding: 16px;
}
.chat-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.keyword-input {
  width: 280px;
}
.loading-state,
.empty-state {
  min-height: 340px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #64748b;
}
.spin {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.session-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.session-row {
  width: 100%;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  padding: 14px;
  display: flex;
  gap: 12px;
  text-align: left;
  cursor: pointer;
}
.session-row:hover {
  border-color: #b9c7dc;
  background: #f8fafc;
}
.session-avatar {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  background: #eef2f7;
  overflow: hidden;
  display: grid;
  place-items: center;
  color: #475569;
  font-weight: 800;
}
.session-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.session-main {
  min-width: 0;
  flex: 1;
}
.session-line,
.session-subline {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.session-line strong {
  color: #111827;
}
.session-line span,
.session-subline span {
  color: #64748b;
  font-size: 13px;
}
.session-main p {
  margin: 8px 0 0;
  color: #334155;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
