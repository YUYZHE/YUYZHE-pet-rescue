<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  CalendarDays,
  ClipboardList,
  HeartHandshake,
  MessageSquareText,
  PawPrint,
  RefreshCw,
  TrendingUp,
  UsersRound
} from 'lucide-vue-next';
import { ElMessage } from 'element-plus';
import { getDashboardSummaryApi } from '@/api/dashboard';
import { useAuthStore } from '@/stores/auth';
import type { DashboardSummary, DistributionItem, TodoItem } from '@/types/dashboard';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const summary = ref<DashboardSummary | null>(null);

const metrics = computed(() => summary.value?.metrics);
const maxTrendValue = computed(() => {
  const values = (summary.value?.adoptionTrend || []).flatMap((item) => [item.adoptions || 0, item.newAnimals || 0]);
  return Math.max(...values, 1);
});
const maxAnimalValue = computed(() => maxDistributionValue(summary.value?.animalStatusDistribution));
const maxFunnelValue = computed(() => maxDistributionValue(summary.value?.adoptionFunnel));

const metricCards = computed(() => [
  {
    label: '在架动物',
    value: metrics.value?.publishedAnimals || 0,
    hint: `动物档案共 ${metrics.value?.totalAnimals || 0} 只`,
    icon: PawPrint,
    accent: 'blue'
  },
  {
    label: '待审核领养',
    value: metrics.value?.pendingAdoptions || 0,
    hint: '需要机构管理员处理',
    icon: ClipboardList,
    accent: 'amber'
  },
  {
    label: '咨询会话',
    value: metrics.value?.activeChats || 0,
    hint: '当前进行中的咨询',
    icon: MessageSquareText,
    accent: 'green'
  },
  {
    label: '本月成功领养',
    value: metrics.value?.monthApprovedAdoptions || 0,
    hint: `完成率 ${formatPercent(metrics.value?.adoptionRate)}`,
    icon: TrendingUp,
    accent: 'purple'
  },
  {
    label: '待查看回访',
    value: metrics.value?.pendingCheckins || 0,
    hint: '用户提交后待确认',
    icon: HeartHandshake,
    accent: 'cyan'
  },
  {
    label: '志愿者待审核',
    value: metrics.value?.pendingVolunteerApplications || 0,
    hint: `服务中 ${metrics.value?.activeVolunteers || 0} 人`,
    icon: UsersRound,
    accent: 'slate'
  },
  {
    label: '活动报名待审核',
    value: metrics.value?.pendingEventParticipants || 0,
    hint: `进行中 ${metrics.value?.activeEvents || 0} 场`,
    icon: CalendarDays,
    accent: 'blue'
  }
]);

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const fetchSummary = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  loading.value = true;
  try {
    const res = await getDashboardSummaryApi(organizationId);
    summary.value = res.data;
  } catch {
    summary.value = null;
  } finally {
    loading.value = false;
  }
};

const goRoute = (path: string) => {
  if (!path) return;
  void router.push(path);
};

const formatDate = (value: string | null | undefined) => value ? value.replace('T', ' ').slice(0, 16) : '—';
const formatShortDate = (value: string) => value?.slice(5) || '—';
const formatPercent = (value: number | undefined) => `${Number(value || 0).toFixed(1)}%`;
const barWidth = (value: number | undefined, max: number) => `${Math.max(4, Math.round(((value || 0) / Math.max(max, 1)) * 100))}%`;
const maxDistributionValue = (items: DistributionItem[] | undefined) => Math.max(...(items || []).map((item) => item.value || 0), 1);
const todoLevelClass = (item: TodoItem) => `todo-item--${item.level || 'info'}`;

onMounted(fetchSummary);

watch(
  () => authStore.currentOrganizationId,
  () => {
    summary.value = null;
    void fetchSummary();
  }
);
</script>

<template>
  <div v-loading="loading" class="page-surface dashboard-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Organization Dashboard</p>
        <h1>机构工作台</h1>
        <p>汇总本机构动物、领养、咨询、回访和志愿者数据，用于日常运营处理。</p>
      </div>
      <el-button :loading="loading" @click="fetchSummary">
        <RefreshCw :size="15" />
        刷新
      </el-button>
    </header>

    <section class="metric-grid">
      <button
        v-for="item in metricCards"
        :key="item.label"
        type="button"
        class="section-panel metric-card"
        :class="`metric-card--${item.accent}`"
      >
        <span class="metric-card__icon"><component :is="item.icon" :size="18" /></span>
        <span class="metric-card__label">{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.hint }}</small>
      </button>
    </section>

    <section class="dashboard-layout">
      <div class="dashboard-main">
        <section class="section-panel panel-block">
          <div class="panel-head">
            <div>
              <h2 class="section-title">近 7 日趋势</h2>
              <p class="muted-text">领养申请与新增动物档案数量</p>
            </div>
          </div>
          <div class="trend-chart">
            <div v-for="item in summary?.adoptionTrend || []" :key="item.date" class="trend-row">
              <span>{{ formatShortDate(item.date) }}</span>
              <div class="trend-bars">
                <i class="trend-bar trend-bar--adoption" :style="{ width: barWidth(item.adoptions, maxTrendValue) }"></i>
                <i class="trend-bar trend-bar--animal" :style="{ width: barWidth(item.newAnimals, maxTrendValue) }"></i>
              </div>
              <strong>{{ item.adoptions }}/{{ item.newAnimals }}</strong>
            </div>
          </div>
          <div class="chart-legend">
            <span><i class="legend-dot adoption"></i>领养申请</span>
            <span><i class="legend-dot animal"></i>新增动物</span>
          </div>
        </section>

        <div class="chart-grid">
          <section class="section-panel panel-block">
            <div class="panel-head compact">
              <h2 class="section-title">动物状态分布</h2>
            </div>
            <div class="distribution-list">
              <div v-for="item in summary?.animalStatusDistribution || []" :key="item.code" class="distribution-row">
                <span>{{ item.label }}</span>
                <div><i :style="{ width: barWidth(item.value, maxAnimalValue) }"></i></div>
                <strong>{{ item.value }}</strong>
              </div>
            </div>
          </section>

          <section class="section-panel panel-block">
            <div class="panel-head compact">
              <h2 class="section-title">领养流程漏斗</h2>
            </div>
            <div class="distribution-list funnel-list">
              <div v-for="item in summary?.adoptionFunnel || []" :key="item.code" class="distribution-row">
                <span>{{ item.label }}</span>
                <div><i :style="{ width: barWidth(item.value, maxFunnelValue) }"></i></div>
                <strong>{{ item.value }}</strong>
              </div>
            </div>
          </section>
        </div>
      </div>

      <aside class="dashboard-side">
        <section class="section-panel panel-block todo-panel">
          <div class="panel-head compact">
            <h2 class="section-title">今日待办</h2>
          </div>
          <button
            v-for="item in summary?.todoList || []"
            :key="item.key"
            type="button"
            class="todo-item"
            :class="todoLevelClass(item)"
            @click="goRoute(item.routePath)"
          >
            <strong>{{ item.count }}</strong>
            <span>
              <b>{{ item.title }}</b>
              <small>{{ item.description }}</small>
            </span>
          </button>
        </section>

        <section class="section-panel panel-block recent-panel">
          <div class="panel-head compact">
            <h2 class="section-title">最近动态</h2>
          </div>
          <div class="recent-scroll">
            <div class="recent-group">
              <h3>领养申请</h3>
              <button v-for="item in summary?.recentAdoptions || []" :key="`a-${item.id}`" type="button" @click="goRoute(item.routePath)">
                <span>
                  <b>{{ item.title }}</b>
                  <small>{{ item.subtitle }}</small>
                </span>
                <em>{{ item.statusText }}</em>
              </button>
            </div>
            <div class="recent-group">
              <h3>咨询消息</h3>
              <button v-for="item in summary?.recentChats || []" :key="`c-${item.id}`" type="button" @click="goRoute(item.routePath)">
                <span>
                  <b>{{ item.title }}</b>
                  <small>{{ item.subtitle }}</small>
                </span>
                <em>{{ formatDate(item.time) }}</em>
              </button>
            </div>
            <div class="recent-group">
              <h3>回访记录</h3>
              <button v-for="item in summary?.recentCheckins || []" :key="`k-${item.id}`" type="button" @click="goRoute(item.routePath)">
                <span>
                  <b>{{ item.title }}</b>
                  <small>{{ item.subtitle }}</small>
                </span>
                <em>{{ item.statusText }}</em>
              </button>
            </div>
          </div>
        </section>
      </aside>
    </section>
  </div>
</template>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
  height: 100%;
  min-height: 0;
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

.metric-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(132px, 1fr));
  gap: 10px;
  flex-shrink: 0;
}

.metric-card {
  position: relative;
  min-height: 96px;
  padding: 12px;
  border: 1px solid #e5e9f2;
  text-align: left;
  cursor: default;
  min-width: 0;
}

.metric-card__icon {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  margin-bottom: 8px;
}

.metric-card__label {
  display: block;
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
}

.metric-card strong {
  display: block;
  margin-top: 2px;
  color: #0f172a;
  font-size: 24px;
  line-height: 30px;
}

.metric-card small {
  display: block;
  margin-top: 2px;
  color: #94a3b8;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.metric-card--blue .metric-card__icon { background: #eff6ff; color: #1d4ed8; }
.metric-card--amber .metric-card__icon { background: #fffbeb; color: #b45309; }
.metric-card--green .metric-card__icon { background: #ecfdf5; color: #047857; }
.metric-card--purple .metric-card__icon { background: #f5f3ff; color: #6d28d9; }
.metric-card--cyan .metric-card__icon { background: #ecfeff; color: #0891b2; }
.metric-card--slate .metric-card__icon { background: #f1f5f9; color: #475569; }

.dashboard-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 16px;
  align-items: start;
  min-width: 0;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.dashboard-main,
.dashboard-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
  min-height: 0;
}

.dashboard-main {
  overflow-y: auto;
  padding-right: 2px;
}

.dashboard-side {
  height: 100%;
  overflow: hidden;
}

.panel-block {
  padding: 16px;
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.panel-head.compact {
  margin-bottom: 12px;
}

.panel-head p {
  margin: 2px 0 0;
  font-size: 12px;
}

.trend-chart {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.trend-row {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) 54px;
  align-items: center;
  gap: 10px;
}

.trend-row > span,
.trend-row > strong {
  color: #64748b;
  font-size: 12px;
}

.trend-row > strong {
  text-align: right;
}

.trend-bars {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.trend-bar {
  display: block;
  height: 9px;
  min-width: 4px;
  border-radius: 999px;
}

.trend-bar--adoption {
  background: #1d4ed8;
}

.trend-bar--animal {
  background: #10b981;
}

.chart-legend {
  display: flex;
  gap: 14px;
  margin-top: 12px;
  color: #64748b;
  font-size: 12px;
}

.chart-legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
}

.legend-dot.adoption { background: #1d4ed8; }
.legend-dot.animal { background: #10b981; }

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.distribution-list {
  display: flex;
  flex-direction: column;
  gap: 11px;
}

.distribution-row {
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr) 34px;
  align-items: center;
  gap: 10px;
}

.distribution-row span,
.distribution-row strong {
  color: #64748b;
  font-size: 12px;
}

.distribution-row strong {
  text-align: right;
}

.distribution-row div {
  height: 10px;
  border-radius: 999px;
  background: #f1f5f9;
  overflow: hidden;
}

.distribution-row i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #3b82f6;
}

.funnel-list .distribution-row i {
  background: #14b8a6;
}

.todo-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: min(300px, 42vh);
  overflow-y: auto;
  flex-shrink: 0;
}

.todo-item {
  display: grid;
  grid-template-columns: 46px minmax(0, 1fr);
  gap: 10px;
  width: 100%;
  padding: 12px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  min-width: 0;
}

.todo-item:hover {
  border-color: #bfdbfe;
  background: #f8fbff;
}

.todo-item strong {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 18px;
}

.todo-item b {
  display: block;
  color: #0f172a;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-item small {
  display: block;
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
}

.todo-item--warning strong { background: #fffbeb; color: #b45309; }
.todo-item--success strong { background: #ecfdf5; color: #047857; }
.todo-item--info strong { background: #f1f5f9; color: #475569; }

.recent-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.recent-scroll {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  overflow-y: auto;
  padding-right: 2px;
}

.recent-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.recent-group h3 {
  margin: 0;
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.recent-group button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  min-height: 42px;
  padding: 8px 0;
  border: 0;
  border-bottom: 1px solid #edf1f7;
  background: transparent;
  text-align: left;
  cursor: pointer;
  min-width: 0;
}

.recent-group button span {
  min-width: 0;
}

.recent-group b {
  display: block;
  color: #0f172a;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-group small {
  display: block;
  margin-top: 2px;
  max-width: 220px;
  color: #64748b;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-group em {
  color: #94a3b8;
  font-size: 12px;
  font-style: normal;
  flex-shrink: 0;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

@media (max-width: 1180px) {
  .metric-grid {
    grid-template-columns: repeat(auto-fit, minmax(128px, 1fr));
  }

  .dashboard-layout {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .dashboard-side {
    height: auto;
    overflow: visible;
  }
}

@media (min-width: 1181px) and (max-width: 1440px) {
  .metric-grid {
    grid-template-columns: repeat(auto-fit, minmax(124px, 1fr));
  }

  .dashboard-layout {
    grid-template-columns: minmax(0, 1fr) 340px;
  }
}

@media (max-width: 760px) {
  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .metric-grid,
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
