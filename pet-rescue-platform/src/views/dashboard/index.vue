<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowRight, Coin, OfficeBuilding, Refresh, TrendCharts, UserFilled } from '@element-plus/icons-vue';
import { getDashboardSummary } from '@/api/platform';
import type { PlatformDashboardRecentItem, PlatformDashboardSummary } from '@/types/platform';

const router = useRouter();
const loading = ref(false);
const summary = ref<PlatformDashboardSummary | null>(null);

const overviewCards = computed(() => {
  const data = summary.value;
  return [
    {
      label: '平台用户',
      value: formatCount(data?.userTotal),
      meta: `正常账号 ${formatCount(data?.activeUserTotal)}`,
      icon: UserFilled,
      tone: 'blue',
      path: '/users'
    },
    {
      label: '救助机构',
      value: formatCount(data?.organizationTotal),
      meta: `启用机构 ${formatCount(data?.activeOrganizationTotal)}`,
      icon: OfficeBuilding,
      tone: 'green',
      path: '/organizations'
    },
    {
      label: '可领养动物',
      value: formatCount(data?.availableAnimalTotal),
      meta: `动物档案 ${formatCount(data?.animalTotal)}`,
      icon: TrendCharts,
      tone: 'amber'
    },
    {
      label: '机构项目捐赠额',
      value: money(data?.donationAmountTotal ?? 0),
      meta: `机构项目 ${formatCount(data?.donationCampaignTotal)}`,
      icon: Coin,
      tone: 'brown'
    }
  ];
});

const actionItems = computed(() => [
  {
    label: '机构入驻审核',
    value: summary.value?.pendingOrganizationApplicationTotal ?? 0,
    desc: '平台需要直接处理的创建机构、加入机构申请。',
    path: '/organization-applications',
    primary: true
  },
  {
    label: '机构侧领养待办',
    value: summary.value?.pendingAdoptionApplicationTotal ?? 0,
    desc: '由机构端处理，平台仅做全局观察。',
    path: '',
    primary: false
  },
  {
    label: '机构侧志愿者待办',
    value: summary.value?.pendingVolunteerApplicationTotal ?? 0,
    desc: '由机构端处理，平台仅做全局观察。',
    path: '',
    primary: false
  }
]);

const ecosystemStats = computed(() => [
  { label: '公益活动', value: formatCount(summary.value?.eventTotal), desc: '机构已发布活动' },
  { label: '机构筹款项目', value: formatCount(summary.value?.donationCampaignTotal), desc: '机构发布项目总数' },
  { label: '领养流程', value: formatCount(totalRecent(summary.value?.recentAdoptionApplications)), desc: '最近流程样本' }
]);

const activityGroups = computed(() => [
  {
    title: '入驻申请动态',
    subtitle: '平台管理员可进入审核列表处理',
    items: summary.value?.recentOrganizationApplications || [],
    empty: '暂无入驻申请',
    actionText: '查看审核',
    path: '/organization-applications'
  },
  {
    title: '机构业务动态',
    subtitle: '领养、活动、机构捐赠记录，只做平台运营观察',
    items: [
      ...(summary.value?.recentAdoptionApplications || []),
      ...(summary.value?.recentEvents || []),
      ...(summary.value?.recentDonationRecords || [])
    ].sort((a, b) => timeValue(b.occurredAt) - timeValue(a.occurredAt)).slice(0, 8),
    empty: '暂无机构业务动态',
    actionText: '',
    path: ''
  }
]);

async function loadData() {
  loading.value = true;
  try {
    const response = await getDashboardSummary();
    summary.value = response.data;
  } catch {
    summary.value = null;
  } finally {
    loading.value = false;
  }
}

function money(value: number) {
  return `￥${Number(value || 0).toFixed(2)}`;
}

function formatCount(value?: number) {
  return String(Number(value || 0));
}

function totalRecent(items?: PlatformDashboardRecentItem[]) {
  return items?.length || 0;
}

function timeValue(value?: string) {
  return value ? new Date(value).getTime() || 0 : 0;
}

function go(path?: string) {
  if (!path) return;
  router.push(path);
}

function itemTime(item: PlatformDashboardRecentItem) {
  if (!item.occurredAt) return '-';
  return item.occurredAt.replace('T', ' ').slice(0, 16);
}

function tagType(item: PlatformDashboardRecentItem) {
  if (item.status === 0 || item.status === 4) return 'warning';
  if (item.status === 1 || item.status === 3 || item.status === 5) return 'success';
  if (item.status === 2 || item.status === 6) return 'danger';
  return 'info';
}

function typeText(type: string) {
  if (type === 'organization_application') return '入驻';
  if (type === 'adoption_application') return '领养';
  if (type === 'donation_record') return '捐赠';
  if (type === 'event') return '活动';
  return '动态';
}

onMounted(loadData);
</script>

<template>
  <div v-loading="loading" class="dashboard-page">
    <header class="dashboard-hero">
      <div>
        <p class="eyebrow">Platform Overview</p>
        <h2>平台运营概览</h2>
        <p class="hero-desc">聚焦平台管理员真正需要处理的事项，同时保留机构侧业务的只读总览。</p>
      </div>
      <el-button :icon="Refresh" @click="loadData">刷新数据</el-button>
    </header>

    <section class="overview-grid" aria-label="核心指标">
      <button
        v-for="card in overviewCards"
        :key="card.label"
        class="overview-card"
        :class="`tone-${card.tone}`"
        type="button"
        @click="go(card.path)"
      >
        <span class="card-icon">
          <el-icon><component :is="card.icon" /></el-icon>
        </span>
        <span class="card-label">{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
        <small>{{ card.meta }}</small>
      </button>
    </section>

    <main class="dashboard-grid">
      <section class="panel action-panel">
        <div class="panel-head">
          <div>
            <h3>待办与风险</h3>
            <p>区分平台可处理事项与机构侧观察项。</p>
          </div>
        </div>

        <div class="action-list">
          <button
            v-for="item in actionItems"
            :key="item.label"
            class="action-item"
            :class="{ primary: item.primary }"
            type="button"
            @click="go(item.path)"
          >
            <span>
              <strong>{{ item.label }}</strong>
              <small>{{ item.desc }}</small>
            </span>
            <em>{{ item.value }}</em>
          </button>
        </div>

        <div class="ecosystem-strip">
          <div v-for="item in ecosystemStats" :key="item.label">
            <strong>{{ item.value }}</strong>
            <span>{{ item.label }}</span>
            <small>{{ item.desc }}</small>
          </div>
        </div>
      </section>

      <section
        v-for="group in activityGroups"
        :key="group.title"
        class="panel activity-panel"
      >
        <div class="panel-head">
          <div>
            <h3>{{ group.title }}</h3>
            <p>{{ group.subtitle }}</p>
          </div>
          <el-button v-if="group.path" link type="primary" @click="go(group.path)">
            {{ group.actionText }}
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div class="activity-list">
          <button
            v-for="item in group.items"
            :key="`${group.title}-${item.type}-${item.id}`"
            class="activity-item"
            :class="{ clickable: Boolean(group.path || item.targetPath) }"
            type="button"
            @click="go(group.path || item.targetPath)"
          >
            <span class="activity-type">{{ typeText(item.type) }}</span>
            <span class="activity-content">
              <strong>{{ item.amount != null ? money(item.amount) : item.title || '-' }}</strong>
              <small>{{ item.amount != null ? item.subtitle : item.subtitle || '暂无补充信息' }}</small>
            </span>
            <span class="activity-meta">
              <el-tag size="small" :type="tagType(item)">{{ item.statusText || '未知' }}</el-tag>
              <small>{{ itemTime(item) }}</small>
            </span>
          </button>
          <el-empty v-if="!group.items.length" :description="group.empty" :image-size="84" />
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.dashboard-page {
  height: calc(100vh - 156px);
  min-height: 640px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: hidden;
}

.dashboard-hero {
  min-height: 112px;
  padding: 22px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  border: 1px solid #e4e9f2;
  border-radius: 10px;
  background: linear-gradient(135deg, #102038 0%, #1f4f63 58%, #2f756a 100%);
  color: #fff;
}

.eyebrow {
  margin: 0 0 6px;
  color: rgb(255 255 255 / 62%);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
}

.dashboard-hero h2 {
  margin: 0;
  font-size: 24px;
  line-height: 32px;
}

.hero-desc {
  margin: 6px 0 0;
  color: rgb(255 255 255 / 72%);
  font-size: 13px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.overview-card {
  min-height: 128px;
  padding: 16px;
  display: grid;
  grid-template-columns: 42px 1fr;
  grid-template-rows: auto 1fr auto;
  align-items: start;
  column-gap: 12px;
  border: 1px solid #e5e9f2;
  border-radius: 10px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.overview-card:hover {
  border-color: #cbd5e1;
  box-shadow: 0 12px 28px rgb(15 23 42 / 8%);
  transform: translateY(-1px);
}

.card-icon {
  grid-row: 1 / span 3;
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  font-size: 20px;
}

.card-label,
.overview-card small {
  color: #64748b;
  font-size: 13px;
}

.overview-card strong {
  align-self: center;
  color: #111827;
  font-size: 30px;
  line-height: 38px;
}

.tone-blue .card-icon {
  background: #eff6ff;
  color: #2563eb;
}

.tone-green .card-icon {
  background: #ecfdf5;
  color: #059669;
}

.tone-amber .card-icon {
  background: #fffbeb;
  color: #d97706;
}

.tone-brown .card-icon {
  background: #f7f1ec;
  color: #9a5a2f;
}

.dashboard-grid {
  min-height: 0;
  flex: 1;
  display: grid;
  grid-template-columns: minmax(340px, 0.92fr) minmax(0, 1.04fr) minmax(0, 1.04fr);
  gap: 14px;
}

.panel {
  min-height: 0;
  padding: 16px;
  display: flex;
  flex-direction: column;
  border: 1px solid #e5e9f2;
  border-radius: 10px;
  background: #fff;
}

.panel-head {
  min-height: 48px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.panel-head h3 {
  margin: 0;
  color: #172033;
  font-size: 16px;
  line-height: 24px;
}

.panel-head p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 12px;
}

.action-list {
  display: grid;
  gap: 10px;
}

.action-item {
  width: 100%;
  padding: 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  border: 1px solid #e8edf5;
  border-radius: 10px;
  background: #f8fafc;
  text-align: left;
  cursor: default;
}

.action-item.primary {
  border-color: #bfdbfe;
  background: #eff6ff;
  cursor: pointer;
}

.action-item strong,
.action-item small {
  display: block;
}

.action-item strong {
  color: #172033;
  font-size: 14px;
}

.action-item small {
  margin-top: 5px;
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
}

.action-item em {
  min-width: 42px;
  color: #172033;
  font-size: 28px;
  font-style: normal;
  font-weight: 800;
  text-align: right;
}

.ecosystem-strip {
  margin-top: auto;
  padding-top: 14px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  border-top: 1px solid #eef2f7;
}

.ecosystem-strip div {
  min-width: 0;
  padding: 12px;
  border-radius: 10px;
  background: #f8fafc;
}

.ecosystem-strip strong,
.ecosystem-strip span,
.ecosystem-strip small {
  display: block;
}

.ecosystem-strip strong {
  color: #172033;
  font-size: 22px;
}

.ecosystem-strip span {
  margin-top: 3px;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
}

.ecosystem-strip small {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 11px;
}

.activity-list {
  min-height: 0;
  flex: 1;
  display: grid;
  align-content: start;
  gap: 10px;
  overflow: auto;
  padding-right: 2px;
}

.activity-item {
  width: 100%;
  min-height: 72px;
  padding: 12px;
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) 96px;
  gap: 12px;
  align-items: center;
  border: 1px solid #edf1f7;
  border-radius: 10px;
  background: #fbfcfe;
  text-align: left;
  cursor: default;
}

.activity-item.clickable {
  cursor: pointer;
}

.activity-item.clickable:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
}

.activity-type {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: #eef2f7;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.activity-content,
.activity-content strong,
.activity-content small,
.activity-meta,
.activity-meta small {
  min-width: 0;
  display: block;
}

.activity-content strong {
  overflow: hidden;
  color: #172033;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.activity-content small {
  margin-top: 5px;
  overflow: hidden;
  color: #64748b;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.activity-meta {
  text-align: right;
}

.activity-meta small {
  margin-top: 6px;
  color: #94a3b8;
  font-size: 11px;
}

@media (max-width: 1280px) {
  .dashboard-page {
    height: auto;
    min-height: calc(100vh - 156px);
    overflow: visible;
  }

  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .activity-list {
    max-height: 360px;
  }
}
</style>
