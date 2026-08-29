<script setup lang="ts">
import { onMounted, reactive, ref, shallowRef } from 'vue';
import { useRouter } from 'vue-router';
import { ClipboardList, Eye, RefreshCw, Search } from 'lucide-vue-next';
import { getAdoptionPageApi } from '@/api/adoption';
import type { AdoptionPageQuery, AdoptionRecord } from '@/types/adoption';
import type { PageResult } from '@/types/api';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { adoptionStatusMap, adoptionStatusColorMap } from '@/constants/status';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const list = shallowRef<AdoptionRecord[]>([]);
const total = ref(0);
const query = reactive<AdoptionPageQuery>({
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  organizationId: authStore.currentOrganizationId || undefined,
  status: undefined,
  keyword: undefined
});

const statusTabs = [
  { label: '全部', value: undefined },
  { label: '待审核', value: 0 },
  { label: '已预约', value: 1 },
  { label: '面谈中', value: 2 },
  { label: '试养中', value: 3 },
  { label: '待确认', value: 4 },
  { label: '已通过', value: 5 },
  { label: '已拒绝', value: 6 },
  { label: '已取消', value: 7 }
];

const fetchList = async () => {
  loading.value = true;
  try {
    const res = await getAdoptionPageApi(query);
    const page = res.data as unknown as PageResult<AdoptionRecord>;
    list.value = page.records;
    total.value = page.total;
  } finally {
    loading.value = false;
  }
};

onMounted(fetchList);

const handleSearch = () => {
  query.pageNo = 1;
  fetchList();
};
const handleStatusChange = (status: number | undefined) => {
  query.status = status;
  query.pageNo = 1;
  fetchList();
};
const handlePageChange = (p: number) => {
  query.pageNo = p;
  fetchList();
};
const handleSizeChange = (s: number) => {
  query.pageSize = s;
  query.pageNo = 1;
  fetchList();
};

const goDetail = (item: AdoptionRecord) => {
  router.push(`/adoptions/${item.applicationId}?orgId=${item.organizationId}`);
};

const statusLabel = (s: number) => (adoptionStatusMap as Record<number, string>)[s] || '—';
const statusTagType = (s: number): 'success' | 'warning' | 'danger' | 'primary' | 'info' => {
  return (adoptionStatusColorMap as Record<number, string>)[s] as any || 'info';
};
const formatDate = (v: string | null | undefined) => v ? v.replace('T', ' ').slice(0, 16) : '—';
const genderLabel = (g: string | null | undefined) => g === 'M' ? '公' : g === 'F' ? '母' : '—';
const formatMatch = (score: number | null | undefined) => {
  if (score === null || score === undefined) return '—';
  return `${(score * 100).toFixed(0)}%`;
};
const matchClass = (score: number | null | undefined) => {
  if (score === null || score === undefined) return 'muted';
  if (score >= 0.7) return 'strong';
  if (score >= 0.4) return 'normal';
  return 'muted';
};
const applicantLabel = (row: AdoptionRecord) => row.applicantName || row.applicantPhone || `用户 #${row.userId || '—'}`;
</script>

<template>
  <div class="page-surface adoption-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Adoption Review</p>
        <h1>领养申请</h1>
        <p>集中处理申请审核、面谈、试养与最终确认流程。</p>
      </div>
      <div class="page-heading__meta">
        <span>当前结果</span>
        <strong>{{ total }}</strong>
      </div>
    </header>

    <div class="status-tabs" aria-label="领养状态筛选">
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

    <div class="section-panel table-panel">
      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索动物名 / 申请人 / 手机号"
            clearable
            class="keyword-input"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-button type="primary" plain @click="handleSearch">搜索</el-button>
        </div>
        <el-button :loading="loading" @click="fetchList">
          <RefreshCw :size="15" />
          刷新
        </el-button>
      </div>

      <div class="table-body">
        <el-table
          v-loading="loading"
          :data="list"
          height="100%"
          row-key="applicationId"
          class="adoption-table"
          empty-text="暂无领养申请"
          @row-click="goDetail"
        >
          <el-table-column label="动物" min-width="210">
            <template #default="{ row }">
              <div class="animal-cell">
                <div class="animal-cover">
                  <img v-if="row.animalCoverUrl" :src="row.animalCoverUrl" :alt="row.animalName" loading="lazy" decoding="async" />
                  <span v-else>—</span>
                </div>
                <div class="animal-cell__main">
                  <strong>{{ row.animalName || '未知动物' }}</strong>
                  <span>
                    {{ row.animalSize || '未知体型' }} · {{ genderLabel(row.animalGender) }}
                    <template v-if="row.animalSterilized === 1"> · 已绝育</template>
                  </span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="申请人" min-width="150">
            <template #default="{ row }">
              <div class="applicant-cell">
                <strong>{{ applicantLabel(row) }}</strong>
                <span v-if="row.applicantPhone && row.applicantName">{{ row.applicantPhone }}</span>
                <span v-else>申请 #{{ row.applicationId }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="状态" width="112">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.currentStatus)" size="small" round>
                {{ row.currentStatusText || statusLabel(row.currentStatus) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="匹配度" width="96" align="center">
            <template #default="{ row }">
              <span class="match-score" :class="matchClass(row.matchScore)">
                {{ formatMatch(row.matchScore) }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="申请时间" width="150">
            <template #default="{ row }">
              <span class="table-date">{{ formatDate(row.applyAt) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="回访" width="76" align="center">
            <template #default="{ row }">
              <span class="checkin-count">{{ row.checkinCount ?? 0 }}</span>
            </template>
          </el-table-column>

          <el-table-column label="申请备注" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="note-text">{{ row.applyNote || '—' }}</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="110" align="center" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click.stop="goDetail(row)">
                <Eye :size="14" style="margin-right: 4px;" />
                详情
              </el-button>
            </template>
          </el-table-column>

          <template #empty>
            <div class="empty-state">
              <ClipboardList :size="38" />
              <p>暂无领养申请</p>
            </div>
          </template>
        </el-table>
      </div>

      <div class="table-panel__foot">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="PAGE_SIZE_OPTIONS"
          layout="total,sizes,prev,pager,next"
          background
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.adoption-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  padding: 16px 20px;
  box-sizing: border-box;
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
  min-width: 112px;
  padding: 10px 14px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  text-align: right;
}

.page-heading__meta span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.page-heading__meta strong {
  display: block;
  color: #0f172a;
  font-size: 22px;
  line-height: 26px;
}

.status-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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
  transition: background-color 0.12s, border-color 0.12s, color 0.12s, box-shadow 0.12s;
}

.status-tab:hover {
  border-color: #cbd5e1;
  color: #334155;
}

.status-tab.active {
  border-color: #1d4ed8;
  background: #eff6ff;
  color: #1d4ed8;
  box-shadow: 0 0 0 3px rgb(29 78 216 / 9%);
}

.table-panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.table-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 12px 16px;
  border-bottom: 1px solid #edf1f7;
  flex-shrink: 0;
}

.table-toolbar__left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.keyword-input {
  width: 300px;
}

.table-body {
  flex: 1;
  min-height: 0;
}

.adoption-table {
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f6faff;
  --el-table-border-color: #edf1f7;
  cursor: pointer;
}

.adoption-table :deep(.el-table__header th) {
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.adoption-table :deep(.el-table__row) {
  transition: background-color 0.08s;
}

.adoption-table :deep(.el-table__cell) {
  color: #334155;
  font-size: 13px;
}

.animal-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.animal-cover {
  width: 46px;
  height: 42px;
  border: 1px solid #e2e8f0;
  border-radius: 7px;
  overflow: hidden;
  background: #f8fafc;
  color: #94a3b8;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.animal-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.animal-cell__main,
.applicant-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.animal-cell__main strong,
.applicant-cell strong {
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.animal-cell__main span,
.applicant-cell span,
.table-date,
.note-text {
  color: #64748b;
  font-size: 12px;
}

.match-score {
  font-size: 13px;
  font-weight: 800;
}

.match-score.strong {
  color: #16a34a;
}

.match-score.normal {
  color: #d97706;
}

.match-score.muted {
  color: #94a3b8;
}

.checkin-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 24px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.empty-state {
  display: grid;
  place-items: center;
  gap: 10px;
  min-height: 260px;
  color: #94a3b8;
}

.empty-state p {
  margin: 0;
  color: #64748b;
  font-size: 14px;
}

.table-panel__foot {
  display: flex;
  justify-content: flex-end;
  padding: 10px 16px;
  border-top: 1px solid #edf1f7;
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .adoption-page {
    padding: 12px;
    gap: 12px;
  }

  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .page-heading__meta {
    text-align: left;
  }

  .status-tabs {
    gap: 6px;
  }

  .status-tab {
    height: 30px;
    padding: 0 11px;
    font-size: 12px;
  }

  .table-panel__head {
    align-items: stretch;
    flex-direction: column;
  }

  .keyword-input {
    width: 100%;
  }
}
</style>
