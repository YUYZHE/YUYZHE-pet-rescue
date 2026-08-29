<script setup lang="ts">
import { computed, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { CalendarDays, CheckCircle2, Edit3, Eye, RefreshCw, Search, UserRoundCheck, XCircle } from 'lucide-vue-next';
import {
  auditOrgEventParticipantApi,
  getOrgEventPageApi,
  getOrgEventParticipantPageApi,
  updateOrgEventStatusApi
} from '@/api/event';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { useAuthStore } from '@/stores/auth';
import type { PageResult } from '@/types/api';
import type { OrgEvent, OrgEventPageQuery, OrgEventParticipant, OrgEventParticipantPageQuery } from '@/types/event';

const authStore = useAuthStore();
const router = useRouter();
const loading = ref(false);
const participantLoading = ref(false);
const list = shallowRef<OrgEvent[]>([]);
const total = ref(0);
const participantDrawerVisible = ref(false);
const previewDrawerVisible = ref(false);
const currentEvent = ref<OrgEvent | null>(null);
const previewEvent = ref<OrgEvent | null>(null);
const participants = shallowRef<OrgEventParticipant[]>([]);
const participantTotal = ref(0);

const query = reactive<OrgEventPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  status: undefined,
  eventType: undefined,
  keyword: undefined
});

const participantQuery = reactive<OrgEventParticipantPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  status: undefined,
  keyword: undefined
});

const statusTabs = [
  { label: '全部', value: undefined },
  { label: '未开始', value: 0 },
  { label: '进行中', value: 1 },
  { label: '已结束', value: 2 },
  { label: '已取消', value: 3 }
];

const eventTypeTabs = [
  { label: '全部类型', value: undefined },
  { label: '普通公益', value: 0 },
  { label: '志愿服务', value: 1 },
  { label: '领养宣传', value: 2 }
];

const participantTabs = [
  { label: '全部', value: undefined },
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '未通过', value: 2 },
  { label: '已参加', value: 3 }
];

const pendingParticipantCount = computed(() => list.value.reduce((sum, item) => sum + Number(item.appliedCount || 0), 0));
const activeEventCount = computed(() => list.value.filter((item) => item.status === 0 || item.status === 1).length);

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const fetchEvents = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  query.organizationId = organizationId;
  loading.value = true;
  try {
    const res = await getOrgEventPageApi(query);
    const page = res.data as PageResult<OrgEvent>;
    list.value = page.records || [];
    total.value = page.total || 0;
  } finally {
    loading.value = false;
  }
};

const fetchParticipants = async () => {
  const organizationId = organizationReady();
  if (!organizationId || !currentEvent.value) return;
  participantQuery.organizationId = organizationId;
  participantLoading.value = true;
  try {
    const res = await getOrgEventParticipantPageApi(currentEvent.value.id, participantQuery);
    const page = res.data as PageResult<OrgEventParticipant>;
    participants.value = page.records || [];
    participantTotal.value = page.total || 0;
  } finally {
    participantLoading.value = false;
  }
};

const openCreate = () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  void router.push('/events/create');
};

const openEdit = (row: OrgEvent) => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  void router.push(`/events/${row.id}/edit`);
};

const changeStatus = async (row: OrgEvent, status: number) => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  await ElMessageBox.confirm(`确认将活动“${row.title}”调整为“${eventStatusText(status)}”？`, '状态调整', {
    type: status === 3 ? 'warning' : 'info',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  });
  await updateOrgEventStatusApi(row.id, { organizationId, status });
  ElMessage.success('活动状态已更新');
  await fetchEvents();
};

const openParticipants = async (row: OrgEvent) => {
  currentEvent.value = row;
  participantQuery.pageNo = 1;
  participantQuery.status = undefined;
  participantQuery.keyword = undefined;
  participantDrawerVisible.value = true;
  await fetchParticipants();
};

const openPreview = (row: OrgEvent) => {
  previewEvent.value = row;
  previewDrawerVisible.value = true;
};

const auditParticipant = async (row: OrgEventParticipant, status: number) => {
  const organizationId = organizationReady();
  if (!organizationId || !currentEvent.value) return;
  await auditOrgEventParticipantApi(currentEvent.value.id, row.id, { organizationId, status });
  ElMessage.success(status === 1 ? '已通过报名' : status === 2 ? '已拒绝报名' : '已标记参加');
  await fetchParticipants();
  await fetchEvents();
};

const handleSearch = () => {
  query.pageNo = 1;
  void fetchEvents();
};

const handleStatusChange = (status: number | undefined) => {
  query.status = status;
  query.pageNo = 1;
  void fetchEvents();
};

const handleEventTypeChange = (eventType: number | undefined) => {
  query.eventType = eventType;
  query.pageNo = 1;
  void fetchEvents();
};

const handlePageChange = (pageNo: number) => {
  query.pageNo = pageNo;
  void fetchEvents();
};

const handleSizeChange = (pageSize: number) => {
  query.pageSize = pageSize;
  query.pageNo = 1;
  void fetchEvents();
};

const handleParticipantStatusChange = (status: number | undefined) => {
  participantQuery.status = status;
  participantQuery.pageNo = 1;
  void fetchParticipants();
};

const formatDate = (value: string | null | undefined) => (value ? value.replace('T', ' ').slice(0, 16) : '—');
const eventStatusText = (status: number) => ['未开始', '进行中', '已结束', '已取消'][status] || '未知';
const eventTypeText = (eventType: number) => ['普通公益', '志愿服务', '领养宣传'][eventType] || '未知';
const markdownPlainText = (value: string | null | undefined) => {
  return (value || '')
    .replace(/^#{1,6}\s+/gm, '')
    .replace(/^>\s?/gm, '')
    .replace(/^\s*[-*]\s+/gm, '')
    .replace(/\*\*([^*]+)\*\*/g, '$1')
    .replace(/`([^`]+)`/g, '$1')
    .trim();
};

const eventTagType = (status: number): 'success' | 'warning' | 'danger' | 'info' => {
  if (status === 0) return 'warning';
  if (status === 1) return 'success';
  if (status === 3) return 'danger';
  return 'info';
};
const participantTagType = (status: number): 'success' | 'warning' | 'danger' | 'info' => {
  if (status === 0) return 'warning';
  if (status === 1 || status === 3) return 'success';
  if (status === 2) return 'danger';
  return 'info';
};

onMounted(fetchEvents);

watch(
  () => authStore.currentOrganizationId,
  () => {
    query.organizationId = authStore.currentOrganizationId || undefined;
    participantQuery.organizationId = authStore.currentOrganizationId || undefined;
    participantDrawerVisible.value = false;
    void fetchEvents();
  }
);
</script>

<template>
  <div class="page-surface event-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Event Operations</p>
        <h1>活动管理</h1>
        <p>发布公益活动，处理用户报名，沉淀志愿服务和机构公益记录。</p>
      </div>
      <div class="page-heading__meta">
        <span>待审核报名</span>
        <strong>{{ pendingParticipantCount }}</strong>
        <span class="meta-divider" />
        <span>进行中活动</span>
        <strong>{{ activeEventCount }}</strong>
      </div>
    </header>

    <div class="status-tabs" aria-label="活动状态筛选">
      <button
        v-for="tab in statusTabs"
        :key="tab.label"
        class="status-tab"
        :class="{ active: query.status === tab.value }"
        type="button"
        @click="handleStatusChange(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <div class="status-tabs" aria-label="活动类型筛选">
      <button
        v-for="tab in eventTypeTabs"
        :key="tab.label"
        class="status-tab"
        :class="{ active: query.eventType === tab.value }"
        type="button"
        @click="handleEventTypeChange(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <section class="section-panel table-panel">
      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索标题 / 地点 / 描述"
            clearable
            class="keyword-input"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-button type="primary" plain @click="handleSearch">搜索</el-button>
        </div>
        <div class="table-toolbar__right">
          <el-button :loading="loading" @click="fetchEvents">
            <RefreshCw :size="15" />
            刷新
          </el-button>
          <el-button type="primary" @click="openCreate">新建活动</el-button>
        </div>
      </div>

      <div class="table-body">
        <el-table v-loading="loading" :data="list" height="100%" row-key="id" class="event-table" empty-text="暂无活动">
          <el-table-column label="活动" min-width="250">
            <template #default="{ row }">
              <div class="event-cell">
                <div class="event-cover">
                  <img v-if="row.coverImage" :src="row.coverImage" :alt="row.title" loading="lazy" />
                  <CalendarDays v-else :size="22" />
                </div>
                <div class="event-cell__main">
                  <strong>{{ row.title }}</strong>
                  <span>{{ row.eventTypeText || eventTypeText(row.eventType) }} · {{ row.location || '地点待定' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="时间" min-width="190">
            <template #default="{ row }">
              <div class="time-cell">
                <span>{{ formatDate(row.startAt) }}</span>
                <span>{{ formatDate(row.endAt) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="104">
            <template #default="{ row }">
              <el-tag :type="eventTagType(row.status)" size="small" round>{{ row.statusText }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="报名" width="150" align="center">
            <template #default="{ row }">
              <div class="count-group">
                <span>{{ row.appliedCount || 0 }} 待审</span>
                <span>{{ row.approvedCount || 0 }} 通过</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="需要志愿者" width="112" align="center">
            <template #default="{ row }">
              <span class="count-pill">{{ row.volunteersNeeded || 0 }} 人</span>
            </template>
          </el-table-column>
          <el-table-column label="正文摘要" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="muted-text">{{ markdownPlainText(row.description) || '暂无正文' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="304" align="center" fixed="right">
            <template #default="{ row }">
              <div class="action-cell">
                <el-button class="table-action" text type="primary" @click="openParticipants(row)">
                  <UserRoundCheck :size="14" />
                  报名
                </el-button>
                <el-button class="table-action" text type="primary" @click="openPreview(row)">
                  <Eye :size="14" />
                  预览
                </el-button>
                <el-button class="table-action" text type="primary" @click="openEdit(row)">
                  <Edit3 :size="14" />
                  编辑
                </el-button>
                <el-dropdown trigger="click">
                  <el-button class="table-action" text type="primary">状态</el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-for="tab in statusTabs.slice(1)" :key="tab.value" @click="changeStatus(row, tab.value as number)">
                        {{ tab.label }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="table-panel__foot">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          :total="total"
          layout="total,sizes,prev,pager,next"
          background
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </section>

    <el-drawer v-model="previewDrawerVisible" size="520px" destroy-on-close @closed="previewEvent = null">
      <template #header>
        <div class="drawer-title">
          <strong>活动预览</strong>
          <span>模拟用户侧公告正文的阅读效果</span>
        </div>
      </template>
      <article v-if="previewEvent" class="event-preview-card">
        <div class="event-preview-cover">
          <img v-if="previewEvent.coverImage" :src="previewEvent.coverImage" :alt="previewEvent.title" />
          <CalendarDays v-else :size="42" />
          <span>{{ previewEvent.eventTypeText || eventTypeText(previewEvent.eventType) }}</span>
        </div>
        <div class="event-preview-body">
          <h2>{{ previewEvent.title }}</h2>
          <div class="event-preview-meta">
            <span>{{ previewEvent.statusText }}</span>
            <span>{{ formatDate(previewEvent.startAt) }} - {{ formatDate(previewEvent.endAt) }}</span>
            <span>{{ previewEvent.location || '地点待定' }}</span>
          </div>
          <div v-if="previewEvent.contentHtml" class="activity-preview reading" v-html="previewEvent.contentHtml"></div>
          <p v-else class="muted-text">{{ previewEvent.description || '暂无活动正文。' }}</p>
        </div>
      </article>
    </el-drawer>

    <el-drawer v-model="participantDrawerVisible" size="640px" destroy-on-close>
      <template #header>
        <div class="drawer-title">
          <strong>活动报名</strong>
          <span v-if="currentEvent">{{ currentEvent.title }}</span>
        </div>
      </template>
      <div class="participant-drawer">
        <div class="status-tabs drawer-tabs">
          <button
            v-for="tab in participantTabs"
            :key="tab.label"
            class="status-tab"
            :class="{ active: participantQuery.status === tab.value }"
            type="button"
            @click="handleParticipantStatusChange(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <el-table v-loading="participantLoading" :data="participants" height="calc(100vh - 220px)" row-key="id">
          <el-table-column label="报名用户" min-width="170">
            <template #default="{ row }">
              <div class="person-cell">
                <span class="person-avatar">{{ row.username?.charAt(0) || '用' }}</span>
                <div>
                  <strong>{{ row.username }}</strong>
                  <span>{{ row.phone || '未填写手机号' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="96">
            <template #default="{ row }">{{ row.roleName || 'attendee' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="96">
            <template #default="{ row }">
              <el-tag :type="participantTagType(row.status)" size="small" round>{{ row.statusText }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="140">
            <template #default="{ row }">{{ formatDate(row.joinedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="158" fixed="right" align="center">
            <template #default="{ row }">
              <div class="action-cell">
                <template v-if="row.status === 0">
                  <el-button text type="success" @click="auditParticipant(row, 1)"><CheckCircle2 :size="14" />通过</el-button>
                  <el-button text type="danger" @click="auditParticipant(row, 2)"><XCircle :size="14" />拒绝</el-button>
                </template>
                <el-button v-else-if="row.status === 1" text type="success" @click="auditParticipant(row, 3)">参加</el-button>
                <span v-else class="muted-text">已处理</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div class="table-panel__foot">
          <el-pagination
            v-model:current-page="participantQuery.pageNo"
            v-model:page-size="participantQuery.pageSize"
            :page-sizes="PAGE_SIZE_OPTIONS"
            :total="participantTotal"
            layout="total,sizes,prev,pager,next"
            background
            @current-change="fetchParticipants"
            @size-change="fetchParticipants"
          />
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.event-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  padding: 16px 20px;
  box-sizing: border-box;
  overflow: hidden;
}

.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-shrink: 0;
}

.page-heading__eyebrow {
  margin: 0 0 4px;
  color: #64748b;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.page-heading h1 {
  margin: 0;
  color: #0f172a;
  font-size: 22px;
  line-height: 30px;
  font-weight: 800;
}

.page-heading p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.page-heading__meta {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-width: 230px;
  padding: 10px 14px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
}

.page-heading__meta span {
  color: #64748b;
  font-size: 12px;
}

.page-heading__meta strong {
  color: #0f172a;
  font-size: 22px;
  line-height: 26px;
}

.meta-divider {
  width: 1px;
  height: 24px;
  background: #e5e9f2;
}

.status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  flex-shrink: 0;
}

.status-tab {
  height: 32px;
  padding: 0 14px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}

.status-tab.active {
  border-color: #1d4ed8;
  background: #eff6ff;
  color: #1d4ed8;
  box-shadow: 0 0 0 3px rgb(29 78 216 / 9%);
}

.table-panel {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
}

.table-panel__head,
.table-panel__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #edf1f7;
  flex-shrink: 0;
}

.table-panel__foot {
  justify-content: flex-end;
  border-top: 1px solid #edf1f7;
  border-bottom: 0;
}

.table-toolbar__left,
.table-toolbar__right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.keyword-input {
  width: 300px;
}

.table-body {
  flex: 1;
  min-height: 0;
}

.event-table {
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f6faff;
  --el-table-border-color: #edf1f7;
}

.event-cell,
.person-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.event-cover {
  width: 54px;
  height: 42px;
  border: 1px solid #e2e8f0;
  border-radius: 7px;
  overflow: hidden;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  background: #f8fafc;
  color: #94a3b8;
}

.event-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.event-cell__main,
.person-cell div,
.time-cell {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}

.event-cell__main strong,
.person-cell strong {
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.event-cell__main span,
.person-cell span,
.time-cell span,
.muted-text {
  color: #64748b;
  font-size: 12px;
}

.count-group {
  display: flex;
  flex-direction: column;
  gap: 2px;
  color: #64748b;
  font-size: 12px;
}

.count-pill {
  display: inline-flex;
  justify-content: center;
  min-width: 52px;
  height: 26px;
  border-radius: 6px;
  align-items: center;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 800;
}

.action-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.table-action {
  min-width: 46px;
  padding: 0 4px;
}

.date-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  width: 100%;
}

.form-tip {
  margin: 6px 0 0;
  color: #94a3b8;
  font-size: 12px;
  line-height: 18px;
}

.activity-preview {
  width: 100%;
  max-height: 220px;
  overflow-y: auto;
  padding: 14px 16px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #f8fafc;
  color: #334155;
  line-height: 1.7;
}

.activity-preview h3 {
  margin: 0 0 8px;
  color: #0f172a;
  font-size: 15px;
  font-weight: 800;
}

.activity-preview p {
  margin: 0 0 10px;
  font-size: 13px;
}

.activity-preview blockquote {
  margin: 0 0 10px;
  padding: 8px 10px;
  border-left: 3px solid #1d4ed8;
  border-radius: 6px;
  background: #eff6ff;
  color: #475569;
  font-size: 13px;
}

.activity-preview ul {
  margin: 0 0 10px;
  padding-left: 18px;
  font-size: 13px;
}

.activity-preview.reading {
  max-height: none;
  overflow: visible;
  padding: 0;
  border: 0;
  background: transparent;
}

.event-preview-card {
  overflow: hidden;
  border: 1px solid #e5e9f2;
  border-radius: 10px;
  background: #fff;
}

.event-preview-cover {
  position: relative;
  height: 180px;
  display: grid;
  place-items: center;
  overflow: hidden;
  background: #eff6ff;
  color: #1d4ed8;
}

.event-preview-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.event-preview-cover span {
  position: absolute;
  left: 14px;
  top: 14px;
  padding: 5px 10px;
  border-radius: 999px;
  background: rgb(255 255 255 / 88%);
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 800;
}

.event-preview-body {
  padding: 18px;
}

.event-preview-body h2 {
  margin: 0;
  color: #0f172a;
  font-size: 20px;
  line-height: 28px;
}

.event-preview-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 10px 0 16px;
  color: #64748b;
  font-size: 12px;
}

.drawer-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.drawer-title strong {
  color: #0f172a;
  font-size: 16px;
}

.drawer-title span {
  color: #64748b;
  font-size: 12px;
}

.participant-drawer {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
}

.drawer-tabs {
  padding-bottom: 2px;
}

.person-avatar {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  background: #edf6ff;
  color: #1d4ed8;
  font-weight: 800;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}
</style>
