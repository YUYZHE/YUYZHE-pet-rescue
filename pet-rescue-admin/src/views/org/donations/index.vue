<script setup lang="ts">
import { computed, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { CircleDollarSign, Edit3, Eye, MoreHorizontal, Plus, RefreshCw, Search } from 'lucide-vue-next';
import { getOrgDonationCampaignPageApi, getOrgDonationRecordPageApi, updateOrgDonationCampaignStatusApi } from '@/api/donation';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { useAuthStore } from '@/stores/auth';
import type { PageResult } from '@/types/api';
import type { OrgDonationCampaign, OrgDonationCampaignPageQuery, OrgDonationRecord, OrgDonationRecordPageQuery } from '@/types/donation';

const authStore = useAuthStore();
const router = useRouter();
const loading = ref(false);
const recordLoading = ref(false);
const list = shallowRef<OrgDonationCampaign[]>([]);
const records = shallowRef<OrgDonationRecord[]>([]);
const total = ref(0);
const recordTotal = ref(0);
const recordDrawerVisible = ref(false);
const currentCampaign = ref<OrgDonationCampaign | null>(null);

const query = reactive<OrgDonationCampaignPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  status: undefined,
  campaignType: undefined,
  keyword: undefined
});

const recordQuery = reactive<OrgDonationRecordPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE
});

const statusTabs = [
  { label: '全部', value: undefined },
  { label: '募集中', value: 0 },
  { label: '已完成', value: 1 },
  { label: '已关闭', value: 2 }
];

const typeTabs = [
  { label: '全部类型', value: undefined },
  { label: '日常救助', value: 0 },
  { label: '医疗救助', value: 1 },
  { label: '物资筹备', value: 2 }
];

const raisedAmount = computed(() => list.value.reduce((sum, item) => sum + Number(item.raisedAmount || 0), 0));
const activeCount = computed(() => list.value.filter((item) => item.status === 0).length);
const donorCount = computed(() => list.value.reduce((sum, item) => sum + Number(item.recordCount || 0), 0));

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const fetchCampaigns = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  query.organizationId = organizationId;
  loading.value = true;
  try {
    const res = await getOrgDonationCampaignPageApi(query);
    const page = res.data as PageResult<OrgDonationCampaign>;
    list.value = page.records || [];
    total.value = page.total || 0;
  } finally {
    loading.value = false;
  }
};

const fetchRecords = async () => {
  const organizationId = organizationReady();
  if (!organizationId || !currentCampaign.value) return;
  recordQuery.organizationId = organizationId;
  recordLoading.value = true;
  try {
    const res = await getOrgDonationRecordPageApi(currentCampaign.value.id, recordQuery);
    const page = res.data as PageResult<OrgDonationRecord>;
    records.value = page.records || [];
    recordTotal.value = page.total || 0;
  } finally {
    recordLoading.value = false;
  }
};

const openCreate = () => {
  if (!organizationReady()) return;
  void router.push('/donations/create');
};

const openEdit = (row: OrgDonationCampaign) => {
  if (!organizationReady()) return;
  void router.push(`/donations/${row.id}/edit`);
};

const openRecords = async (row: OrgDonationCampaign) => {
  currentCampaign.value = row;
  recordQuery.pageNo = 1;
  recordDrawerVisible.value = true;
  await fetchRecords();
};

const changeStatus = async (row: OrgDonationCampaign, status: number) => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  await ElMessageBox.confirm(`确认将“${row.title}”调整为“${statusText(status)}”？`, '状态调整', {
    type: status === 2 ? 'warning' : 'info',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  });
  await updateOrgDonationCampaignStatusApi(row.id, { organizationId, status });
  ElMessage.success('捐赠项目状态已更新');
  await fetchCampaigns();
};

const handleSearch = () => {
  query.pageNo = 1;
  void fetchCampaigns();
};

const handleStatusChange = (status: number | undefined) => {
  query.status = status;
  query.pageNo = 1;
  void fetchCampaigns();
};

const handleTypeChange = (campaignType: number | undefined) => {
  query.campaignType = campaignType;
  query.pageNo = 1;
  void fetchCampaigns();
};

const progressPercent = (row: OrgDonationCampaign) => {
  const target = Number(row.targetAmount || 0);
  if (target <= 0) return 0;
  return Math.min(100, Math.round((Number(row.raisedAmount || 0) / target) * 100));
};
const progressBarStyle = (row: OrgDonationCampaign) => {
  const value = progressPercent(row);
  return { width: `${value > 0 ? Math.max(value, 3) : 0}%` };
};

const money = (value: number | string | null | undefined) => `￥${Number(value || 0).toFixed(2)}`;
const formatDate = (value: string | null | undefined) => (value ? value.replace('T', ' ').slice(0, 16) : '—');
const statusText = (status: number) => ['募集中', '已完成', '已关闭'][status] || '未知';
const statusTagType = (status: number): 'success' | 'warning' | 'info' => {
  if (status === 0) return 'success';
  if (status === 1) return 'warning';
  return 'info';
};

onMounted(fetchCampaigns);
</script>

<template>
  <div class="page-surface donation-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Donation Campaigns</p>
        <h1>捐赠项目</h1>
        <p>管理机构发起的救助筹款项目，查看用户模拟捐赠记录。</p>
      </div>
      <div class="page-actions">
        <el-button @click="fetchCampaigns">
          <RefreshCw :size="15" />
          刷新
        </el-button>
        <el-button type="primary" @click="openCreate">
          <Plus :size="15" />
          新建项目
        </el-button>
      </div>
    </header>

    <section class="metric-grid">
      <article class="metric-card">
        <span>本页募集中</span>
        <strong>{{ activeCount }}</strong>
      </article>
      <article class="metric-card">
        <span>本页筹得</span>
        <strong>{{ money(raisedAmount) }}</strong>
      </article>
      <article class="metric-card">
        <span>本页捐赠笔数</span>
        <strong>{{ donorCount }}</strong>
      </article>
    </section>

    <section class="section-panel list-panel">
      <div class="filter-bar">
        <el-segmented :model-value="query.status" :options="statusTabs" @change="handleStatusChange" />
        <el-segmented :model-value="query.campaignType" :options="typeTabs" @change="handleTypeChange" />
        <div class="search-box">
          <el-input v-model="query.keyword" clearable placeholder="搜索项目标题" @keyup.enter="handleSearch">
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" class="data-table" height="100%">
        <el-table-column label="项目" min-width="300">
          <template #default="{ row }">
            <div class="campaign-cell">
              <img v-if="row.coverImage" :src="row.coverImage" alt="捐赠封面" />
              <div v-else class="campaign-placeholder"><CircleDollarSign :size="22" /></div>
              <div>
                <strong>{{ row.title }}</strong>
                <span>{{ row.description || '暂无摘要' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ row.campaignTypeText }}</template>
        </el-table-column>
        <el-table-column label="筹款进度" min-width="220">
          <template #default="{ row }">
            <div class="progress-cell">
              <div>
                <strong>{{ money(row.raisedAmount) }}</strong>
                <span>/ {{ money(row.targetAmount) }}</span>
                <em>{{ progressPercent(row) }}%</em>
              </div>
              <div class="donation-progress-track">
                <div class="donation-progress-fill" :style="progressBarStyle(row)"></div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="捐赠笔数" prop="recordCount" width="100" align="center" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" effect="light">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="170">
          <template #default="{ row }">{{ formatDate(row.startAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="214" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-group">
              <el-button size="small" @click="openRecords(row)">
                <Eye :size="14" />
                记录
              </el-button>
              <el-button size="small" type="primary" plain @click="openEdit(row)">
                <Edit3 :size="14" />
                编辑
              </el-button>
            </div>
            <el-dropdown trigger="click">
              <el-button class="more-action" size="small" circle>
                <MoreHorizontal :size="15" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="changeStatus(row, 0)">设为募集中</el-dropdown-item>
                  <el-dropdown-item @click="changeStatus(row, 1)">设为已完成</el-dropdown-item>
                  <el-dropdown-item divided @click="changeStatus(row, 2)">关闭项目</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          layout="total, sizes, prev, pager, next"
          :total="total"
          @size-change="fetchCampaigns"
          @current-change="fetchCampaigns"
        />
      </div>
    </section>

    <el-drawer v-model="recordDrawerVisible" size="720px" :title="currentCampaign?.title || '捐赠记录'">
      <el-table v-loading="recordLoading" :data="records" height="calc(100vh - 180px)">
        <el-table-column label="捐赠人" min-width="130">
          <template #default="{ row }">{{ row.anonymous ? '匿名用户' : row.username || `用户 #${row.userId}` }}</template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><el-tag type="success">{{ row.statusText }}</el-tag></template>
        </el-table-column>
        <el-table-column label="留言" prop="remark" min-width="180" show-overflow-tooltip />
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatDate(row.paidAt || row.donateAt) }}</template>
        </el-table-column>
      </el-table>
      <div class="pagination-row drawer-pagination">
        <el-pagination
          v-model:current-page="recordQuery.pageNo"
          v-model:page-size="recordQuery.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          layout="total, sizes, prev, pager, next"
          :total="recordTotal"
          @size-change="fetchRecords"
          @current-change="fetchRecords"
        />
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.donation-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.page-heading,
.filter-bar,
.page-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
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
}

.page-heading p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  flex-shrink: 0;
}

.metric-card {
  padding: 16px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
}

.metric-card span {
  color: #64748b;
  font-size: 12px;
}

.metric-card strong {
  display: block;
  margin-top: 8px;
  color: #0f172a;
  font-size: 22px;
}

.list-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  flex: 1;
  min-height: 0;
  padding: 16px;
}

.search-box {
  display: flex;
  gap: 8px;
  margin-left: auto;
  width: 300px;
}

.campaign-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.campaign-cell img,
.campaign-placeholder {
  width: 70px;
  height: 48px;
  flex: 0 0 auto;
  border-radius: 8px;
}

.campaign-cell img {
  object-fit: cover;
}

.campaign-placeholder {
  display: grid;
  place-items: center;
  background: #eef6f2;
  color: #15803d;
}

.campaign-cell strong,
.campaign-cell span {
  display: block;
}

.campaign-cell strong {
  color: #0f172a;
  font-size: 14px;
}

.campaign-cell span {
  max-width: 360px;
  overflow: hidden;
  color: #64748b;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.progress-cell > div {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-bottom: 6px;
}

.progress-cell em {
  margin-left: auto;
  color: #64748b;
  font-size: 12px;
  font-style: normal;
  font-weight: 700;
}

.progress-cell strong {
  color: #15803d;
}

.progress-cell span {
  color: #64748b;
  font-size: 12px;
}

.donation-progress-track {
  height: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf4ef;
  box-shadow: inset 0 0 0 1px rgba(21, 128, 61, 0.08);
}

.donation-progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #15803d, #4ade80);
  transition: width 0.25s ease;
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

.drawer-pagination {
  margin-top: 14px;
}

.action-group {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-right: 8px;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

.more-action :deep(.lucide) {
  margin-right: 0;
}
</style>
