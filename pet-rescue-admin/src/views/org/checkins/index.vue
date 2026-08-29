<script setup lang="ts">
import { computed, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import {
  CalendarDays,
  Edit3,
  Eye,
  ImageIcon,
  MessageSquareText,
  PlayCircle,
  RefreshCw,
  Search,
  Star
} from 'lucide-vue-next';
import {
  getAdoptionCheckinSummaryPageApi,
  getAdoptionDetailApi,
  updateAdoptionCheckinRemarkApi
} from '@/api/adoption';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { adoptionStatusColorMap, adoptionStatusMap } from '@/constants/status';
import { useAuthStore } from '@/stores/auth';
import type { PageResult } from '@/types/api';
import type {
  AdoptionCheckin,
  AdoptionCheckinPageQuery,
  AdoptionCheckinSummaryRecord,
  AdoptionDetail
} from '@/types/adoption';

interface EditingCheckin {
  id: number;
  organizationId: number;
  title: string;
  subtitle: string;
  remark: string | null;
}

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const detailLoading = ref(false);
const savingRemark = ref(false);
const list = shallowRef<AdoptionCheckinSummaryRecord[]>([]);
const detail = shallowRef<AdoptionDetail | null>(null);
const total = ref(0);
const drawerVisible = ref(false);
const videoPreviewVisible = ref(false);
const videoPreviewUrl = ref('');
const imagePreviewVisible = ref(false);
const imagePreviewUrls = ref<string[]>([]);
const imagePreviewIndex = ref(0);
const remarkDialogVisible = ref(false);
const editingCheckin = ref<EditingCheckin | null>(null);
const expandedMediaIds = ref<Set<number>>(new Set());
const remarkForm = reactive({
  remark: ''
});

const query = reactive<AdoptionCheckinPageQuery>({
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  organizationId: authStore.currentOrganizationId || undefined,
  status: undefined,
  keyword: undefined
});

const statusTabs = [
  { label: '全部', value: undefined },
  { label: '试养中', value: 3 },
  { label: '已通过', value: 5 },
  { label: '已拒绝', value: 6 },
  { label: '已取消', value: 7 }
];

const currentImageUrl = computed(() => imagePreviewUrls.value[imagePreviewIndex.value] || '');
const totalCheckinCount = computed(() => list.value.reduce((sum, item) => sum + (item.checkinCount || 0), 0));
const averageRating = computed(() => {
  const ratings = list.value
    .map((item) => item.latestRating)
    .filter((item): item is number => typeof item === 'number');
  if (ratings.length === 0) return '—';
  return (ratings.reduce((sum, item) => sum + item, 0) / ratings.length).toFixed(1);
});

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const fetchList = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  query.organizationId = organizationId;
  loading.value = true;
  try {
    const res = await getAdoptionCheckinSummaryPageApi(query);
    const page = res.data as unknown as PageResult<AdoptionCheckinSummaryRecord>;
    list.value = page.records || [];
    total.value = page.total || 0;
  } finally {
    loading.value = false;
  }
};

const reloadDetail = async () => {
  if (!detail.value) return;
  const organizationId = detail.value.organizationId || organizationReady();
  if (!organizationId) return;
  detailLoading.value = true;
  try {
    const res = await getAdoptionDetailApi(detail.value.applicationId, organizationId);
    detail.value = res.data;
  } finally {
    detailLoading.value = false;
  }
};

const openCheckinDrawer = async (row: AdoptionCheckinSummaryRecord) => {
  drawerVisible.value = true;
  detail.value = null;
  expandedMediaIds.value = new Set();
  detailLoading.value = true;
  try {
    const res = await getAdoptionDetailApi(row.applicationId, row.organizationId);
    detail.value = res.data;
  } finally {
    detailLoading.value = false;
  }
};

const handleSearch = () => {
  query.pageNo = 1;
  void fetchList();
};

const handleStatusChange = (status: number | undefined) => {
  query.status = status;
  query.pageNo = 1;
  void fetchList();
};

const handlePageChange = (pageNo: number) => {
  query.pageNo = pageNo;
  void fetchList();
};

const handleSizeChange = (pageSize: number) => {
  query.pageSize = pageSize;
  query.pageNo = 1;
  void fetchList();
};

const goAdoptionDetail = (row: AdoptionCheckinSummaryRecord) => {
  router.push(`/adoptions/${row.applicationId}?orgId=${row.organizationId}`);
};

const openVideoPreview = (url: string) => {
  videoPreviewUrl.value = url;
  videoPreviewVisible.value = true;
};

const openImagePreview = (urls: string[], index: number) => {
  imagePreviewUrls.value = urls;
  imagePreviewIndex.value = index;
  imagePreviewVisible.value = true;
};

const shiftImage = (step: number) => {
  if (imagePreviewUrls.value.length <= 1) return;
  const total = imagePreviewUrls.value.length;
  imagePreviewIndex.value = (imagePreviewIndex.value + step + total) % total;
};

const openRemarkDialog = (item: EditingCheckin) => {
  editingCheckin.value = item;
  remarkForm.remark = item.remark || '';
  remarkDialogVisible.value = true;
};

const openLatestRemarkDialog = (row: AdoptionCheckinSummaryRecord) => {
  if (!row.latestCheckinId) {
    ElMessage.warning('暂无可备注的回访记录');
    return;
  }
  openRemarkDialog({
    id: row.latestCheckinId,
    organizationId: row.organizationId,
    title: row.animalName || '未知动物',
    subtitle: `${applicantLabel(row)} · ${formatDate(row.latestCheckAt)}`,
    remark: row.latestRemark
  });
};

const openCheckinRemarkDialog = (checkin: AdoptionCheckin) => {
  const currentDetail = detail.value;
  if (!currentDetail) return;
  openRemarkDialog({
    id: checkin.id,
    organizationId: currentDetail.organizationId,
    title: currentDetail.animalName || '未知动物',
    subtitle: `${currentDetail.applicantName || currentDetail.applicantPhone || '未知申请人'} · ${formatDate(checkin.checkAt)}`,
    remark: checkin.remark || null
  });
};

const saveRemark = async () => {
  const item = editingCheckin.value;
  if (!item) return;
  savingRemark.value = true;
  try {
    await updateAdoptionCheckinRemarkApi(item.id, {
      organizationId: item.organizationId,
      remark: remarkForm.remark.trim() || undefined
    });
    ElMessage.success('回访备注已保存');
    remarkDialogVisible.value = false;
    await fetchList();
    await reloadDetail();
  } finally {
    savingRemark.value = false;
  }
};

const formatDate = (value: string | null | undefined) => (value ? value.replace('T', ' ').slice(0, 16) : '—');
const applicantLabel = (row: AdoptionCheckinSummaryRecord) => row.applicantName || row.applicantPhone || `用户 #${row.userId || '—'}`;
const statusLabel = (status: number) => (adoptionStatusMap as Record<number, string>)[status] || '—';
const statusTagType = (status: number): 'success' | 'warning' | 'danger' | 'primary' | 'info' => {
  return ((adoptionStatusColorMap as Record<number, string>)[status] as any) || 'info';
};
const mediaCountText = (row: AdoptionCheckinSummaryRecord) => {
  const imageCount = row.latestPhotoCount || 0;
  const videoCount = row.latestVideoCount || 0;
  if (imageCount === 0 && videoCount === 0) return '无媒体';
  return `${imageCount} 图 / ${videoCount} 视频`;
};
const checkinPhotos = (checkin: AdoptionCheckin) => checkin.photoUrls || [];
const checkinVideos = (checkin: AdoptionCheckin) => checkin.videoUrls || [];
const visibleCheckinPhotos = (checkin: AdoptionCheckin) => checkinPhotos(checkin).slice(0, 6);
const hiddenCheckinPhotoCount = (checkin: AdoptionCheckin) => Math.max(checkinPhotos(checkin).length - 6, 0);
const hasCheckinMedia = (checkin: AdoptionCheckin) => checkinPhotos(checkin).length > 0 || checkinVideos(checkin).length > 0;
const isCheckinMediaExpanded = (checkin: AdoptionCheckin) => expandedMediaIds.value.has(checkin.id);
const toggleCheckinMedia = (checkin: AdoptionCheckin) => {
  const next = new Set(expandedMediaIds.value);
  if (next.has(checkin.id)) {
    next.delete(checkin.id);
  } else {
    next.add(checkin.id);
  }
  expandedMediaIds.value = next;
};
const checkinMediaText = (checkin: AdoptionCheckin) => {
  const imageCount = checkinPhotos(checkin).length;
  const videoCount = checkinVideos(checkin).length;
  if (imageCount === 0 && videoCount === 0) return '无媒体';
  return `${imageCount} 张图片 / ${videoCount} 个视频`;
};

onMounted(fetchList);

watch(
  () => authStore.currentOrganizationId,
  () => {
    query.organizationId = authStore.currentOrganizationId || undefined;
    query.pageNo = 1;
    drawerVisible.value = false;
    detail.value = null;
    void fetchList();
  }
);
</script>

<template>
  <div class="page-surface checkin-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Adoption Check-in</p>
        <h1>回访管理</h1>
        <p>按领养申请汇总回访，列表看最近情况，完整文字和媒体在详情中处理。</p>
      </div>
      <div class="page-heading__meta">
        <span>当前动物</span>
        <strong>{{ total }}</strong>
      </div>
    </header>

    <div class="status-tabs" aria-label="回访状态筛选">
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

    <section class="section-panel table-panel">
      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索动物 / 申请人 / 手机 / 最近回访"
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
          <span class="summary-text">本页回访 {{ totalCheckinCount }} 条，最近评分均值 {{ averageRating }}</span>
          <el-button :loading="loading" @click="fetchList">
            <RefreshCw :size="15" />
            刷新
          </el-button>
        </div>
      </div>

      <div class="table-body">
        <el-table
          v-loading="loading"
          :data="list"
          height="100%"
          row-key="applicationId"
          class="checkin-table"
          empty-text="暂无回访记录"
        >
          <el-table-column label="动物" min-width="220">
            <template #default="{ row }">
              <div class="animal-cell">
                <div class="animal-cover">
                  <img v-if="row.animalCoverUrl" :src="row.animalCoverUrl" :alt="row.animalName || '动物封面'" loading="lazy" decoding="async" />
                  <span v-else>—</span>
                </div>
                <div class="animal-cell__main">
                  <strong>{{ row.animalName || '未知动物' }}</strong>
                  <span>申请 #{{ row.applicationId }}</span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="申请人" min-width="160">
            <template #default="{ row }">
              <div class="applicant-cell">
                <strong>{{ applicantLabel(row) }}</strong>
                <span>{{ row.applicantPhone || '未填写手机号' }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="状态" width="108">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.currentStatus)" size="small" round>
                {{ row.currentStatusText || statusLabel(row.currentStatus) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="回访次数" width="96" align="center">
            <template #default="{ row }">
              <span class="count-pill">{{ row.checkinCount || 0 }}</span>
            </template>
          </el-table-column>

          <el-table-column label="最近回访" min-width="300">
            <template #default="{ row }">
              <div class="content-cell">
                <p>{{ row.latestContentText || '未填写文字，仅上传媒体' }}</p>
                <span>{{ mediaCountText(row) }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="最近评分" width="96" align="center">
            <template #default="{ row }">
              <span v-if="row.latestRating" class="rating-cell">
                <Star :size="14" />
                {{ row.latestRating }}
              </span>
              <span v-else class="muted-text">—</span>
            </template>
          </el-table-column>

          <el-table-column label="最近时间" width="150">
            <template #default="{ row }">
              <span class="table-date">{{ formatDate(row.latestCheckAt) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="最近备注" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="note-text">{{ row.latestRemark || '暂无备注' }}</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="196" align="center" fixed="right">
            <template #default="{ row }">
              <div class="action-cell">
                <el-button class="table-action" text type="primary" @click="openCheckinDrawer(row)">
                  <MessageSquareText :size="14" />
                  回访记录
                </el-button>
                <el-button class="table-action" text type="primary" @click="goAdoptionDetail(row)">
                  <Eye :size="14" />
                  申请详情
                </el-button>
                <el-button class="table-action" text type="primary" @click="openLatestRemarkDialog(row)">
                  <Edit3 :size="14" />
                  备注
                </el-button>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <div class="empty-state">
              <Star :size="38" />
              <p>暂无回访记录</p>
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
    </section>

    <el-drawer v-model="drawerVisible" size="620px" class="checkin-drawer" destroy-on-close>
      <template #header>
        <div class="drawer-title">
          <strong>回访记录</strong>
          <span v-if="detail">{{ detail.animalName || '未知动物' }} · {{ detail.applicantName || detail.applicantPhone || '未知申请人' }}</span>
        </div>
      </template>

      <div v-loading="detailLoading" class="drawer-body">
        <template v-if="detail">
          <div class="detail-summary">
            <div class="animal-cover large">
              <img
                v-if="detail.animalCoverUrl"
                :src="detail.animalCoverUrl"
                :alt="detail.animalName || '动物封面'"
                loading="lazy"
                decoding="async"
              />
              <span v-else>—</span>
            </div>
            <div>
              <strong>{{ detail.animalName || '未知动物' }}</strong>
              <span>{{ detail.applicantName || detail.applicantPhone || '未知申请人' }} · {{ detail.applicantPhone || '未填写手机号' }}</span>
              <el-tag :type="statusTagType(detail.currentStatus)" size="small" round>
                {{ detail.currentStatusText || statusLabel(detail.currentStatus) }}
              </el-tag>
            </div>
          </div>

          <div v-if="detail.checkinList?.length" class="checkin-timeline">
            <article v-for="checkin in detail.checkinList" :key="checkin.id" class="checkin-item">
              <header class="checkin-item__header">
                <span><CalendarDays :size="14" /> {{ formatDate(checkin.checkAt) }}</span>
                <span v-if="checkin.rating" class="rating-cell"><Star :size="14" /> {{ checkin.rating }}</span>
              </header>

              <p class="checkin-content">{{ checkin.contentText || '未填写文字内容' }}</p>
              <div class="checkin-media-bar">
                <span>{{ checkinMediaText(checkin) }}</span>
                <button v-if="hasCheckinMedia(checkin)" type="button" @click="toggleCheckinMedia(checkin)">
                  {{ isCheckinMediaExpanded(checkin) ? '收起媒体' : '查看媒体' }}
                </button>
              </div>

              <div v-if="isCheckinMediaExpanded(checkin) && checkinPhotos(checkin).length" class="photo-grid">
                <button
                  v-for="(url, index) in visibleCheckinPhotos(checkin)"
                  :key="`photo-${checkin.id}-${index}`"
                  type="button"
                  @click="openImagePreview(checkinPhotos(checkin), index)"
                >
                  <img :src="url" alt="回访图片" loading="lazy" decoding="async" />
                </button>
                <button
                  v-if="hiddenCheckinPhotoCount(checkin) > 0"
                  type="button"
                  class="photo-more"
                  @click="openImagePreview(checkinPhotos(checkin), 6)"
                >
                  +{{ hiddenCheckinPhotoCount(checkin) }}
                </button>
              </div>

              <div v-if="isCheckinMediaExpanded(checkin) && checkinVideos(checkin).length" class="video-list">
                <button
                  v-for="(url, index) in checkinVideos(checkin)"
                  :key="`video-${checkin.id}-${index}`"
                  type="button"
                  @click="openVideoPreview(url)"
                >
                  <PlayCircle :size="16" />
                  视频 {{ index + 1 }}
                </button>
              </div>

              <footer class="checkin-item__footer">
                <span>{{ checkin.remark || '暂无机构备注' }}</span>
                <el-button text type="primary" @click="openCheckinRemarkDialog(checkin)">
                  <Edit3 :size="14" />
                  编辑备注
                </el-button>
              </footer>
            </article>
          </div>

          <div v-else class="empty-state compact">
            <Star :size="32" />
            <p>暂无回访记录</p>
          </div>
        </template>
      </div>
    </el-drawer>

    <el-dialog v-model="remarkDialogVisible" title="回访备注" width="460px">
      <div v-if="editingCheckin" class="remark-context">
        <strong>{{ editingCheckin.title }}</strong>
        <span>{{ editingCheckin.subtitle }}</span>
      </div>
      <el-input
        v-model="remarkForm.remark"
        type="textarea"
        maxlength="200"
        show-word-limit
        :rows="4"
        placeholder="填写机构内部备注，如需再次电话确认、照片清晰、状态良好等"
      />
      <template #footer>
        <el-button @click="remarkDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingRemark" @click="saveRemark">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="videoPreviewVisible" title="回访视频" width="720px" class="video-dialog">
      <video v-if="videoPreviewUrl" class="preview-video" :src="videoPreviewUrl" controls autoplay></video>
    </el-dialog>

    <el-dialog v-model="imagePreviewVisible" title="回访图片" width="760px" class="image-dialog">
      <div class="image-preview">
        <button v-if="imagePreviewUrls.length > 1" type="button" class="image-nav prev" @click="shiftImage(-1)">‹</button>
        <img v-if="currentImageUrl" :src="currentImageUrl" alt="回访图片预览" />
        <div v-else class="image-empty">
          <ImageIcon :size="28" />
          图片无法预览
        </div>
        <button v-if="imagePreviewUrls.length > 1" type="button" class="image-nav next" @click="shiftImage(1)">›</button>
      </div>
      <div v-if="imagePreviewUrls.length > 1" class="image-thumbs">
        <button
          v-for="(url, index) in imagePreviewUrls"
          :key="`${url}-${index}`"
          type="button"
          :class="{ active: index === imagePreviewIndex }"
          @click="imagePreviewIndex = index"
        >
          <img :src="url" alt="回访图片缩略图" />
        </button>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.checkin-page {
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

.table-toolbar__left,
.table-toolbar__right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.summary-text {
  color: #64748b;
  font-size: 12px;
}

.keyword-input {
  width: 320px;
}

.table-body {
  flex: 1;
  min-height: 0;
}

.checkin-table {
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f6faff;
  --el-table-border-color: #edf1f7;
}

.checkin-table :deep(.el-table__header th) {
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.checkin-table :deep(.el-table__cell) {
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

.animal-cover.large {
  width: 62px;
  height: 56px;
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
.note-text,
.muted-text {
  color: #64748b;
  font-size: 12px;
}

.content-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.content-cell p {
  margin: 0;
  color: #334155;
  font-size: 13px;
  line-height: 20px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.content-cell span {
  color: #94a3b8;
  font-size: 12px;
}

.count-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 24px;
  padding: 0 9px;
  border-radius: 999px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 800;
}

.rating-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #d97706;
  font-size: 13px;
  font-weight: 800;
}

.action-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  min-width: 0;
}

.table-action {
  min-width: 48px;
  padding: 0 4px;
}

.table-panel__foot {
  display: flex;
  justify-content: flex-end;
  padding: 10px 16px;
  border-top: 1px solid #edf1f7;
  flex-shrink: 0;
}

.empty-state {
  display: grid;
  place-items: center;
  gap: 10px;
  min-height: 260px;
  color: #94a3b8;
}

.empty-state.compact {
  min-height: 180px;
}

.empty-state p {
  margin: 0;
  color: #64748b;
  font-size: 14px;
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

.drawer-body {
  min-height: 260px;
}

.detail-summary {
  display: flex;
  gap: 12px;
  padding: 12px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #f8fafc;
}

.detail-summary > div:last-child {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
  min-width: 0;
}

.detail-summary strong {
  color: #0f172a;
  font-size: 15px;
}

.detail-summary span {
  color: #64748b;
  font-size: 12px;
}

.checkin-timeline {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 14px;
}

.checkin-item {
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  padding: 13px;
}

.checkin-item__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.checkin-item__header span:first-child {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
}

.checkin-content {
  margin: 10px 0 0;
  color: #334155;
  font-size: 13px;
  line-height: 22px;
  white-space: pre-wrap;
  word-break: break-word;
}

.checkin-media-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 8px;
}

.checkin-media-bar span {
  color: #94a3b8;
  font-size: 12px;
}

.checkin-media-bar button {
  height: 26px;
  padding: 0 10px;
  border: 1px solid #bfdbfe;
  border-radius: 7px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(82px, 1fr));
  gap: 8px;
  margin-top: 10px;
}

.photo-grid button {
  aspect-ratio: 1;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
  padding: 0;
  background: #f8fafc;
  cursor: pointer;
}

.photo-grid .photo-more {
  color: #475569;
  font-size: 16px;
  font-weight: 800;
}

.photo-grid img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.video-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.video-list button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 11px;
  border: 1px solid #bfdbfe;
  border-radius: 8px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.checkin-item__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #edf1f7;
}

.checkin-item__footer span {
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
  word-break: break-word;
}

.remark-context {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8fafc;
}

.remark-context strong {
  color: #0f172a;
  font-size: 14px;
}

.remark-context span {
  color: #64748b;
  font-size: 12px;
}

.preview-video {
  width: 100%;
  max-height: 65vh;
  border-radius: 8px;
  background: #000;
}

.image-preview {
  position: relative;
  min-height: 420px;
  border-radius: 8px;
  background: #0f172a;
  display: grid;
  place-items: center;
  overflow: hidden;
}

.image-preview img {
  max-width: 100%;
  max-height: 68vh;
  object-fit: contain;
}

.image-empty {
  display: grid;
  place-items: center;
  gap: 10px;
  color: #cbd5e1;
  font-size: 13px;
}

.image-nav {
  position: absolute;
  top: 50%;
  z-index: 1;
  width: 36px;
  height: 52px;
  border: 0;
  border-radius: 8px;
  background: rgb(15 23 42 / 58%);
  color: #fff;
  font-size: 32px;
  line-height: 1;
  cursor: pointer;
  transform: translateY(-50%);
}

.image-nav.prev {
  left: 12px;
}

.image-nav.next {
  right: 12px;
}

.image-thumbs {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  overflow-x: auto;
}

.image-thumbs button {
  width: 56px;
  height: 48px;
  border: 2px solid transparent;
  border-radius: 8px;
  padding: 0;
  overflow: hidden;
  background: #f8fafc;
  cursor: pointer;
  flex: 0 0 auto;
}

.image-thumbs button.active {
  border-color: #1d4ed8;
}

.image-thumbs img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

:deep(.checkin-drawer .el-drawer__body) {
  padding: 0 20px 20px;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .checkin-page {
    padding: 12px;
    gap: 12px;
  }

  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .page-heading__meta {
    min-width: 0;
    text-align: left;
  }

  .table-panel__head {
    align-items: stretch;
    flex-direction: column;
  }

  .table-toolbar__left,
  .table-toolbar__right,
  .keyword-input {
    width: 100%;
  }
}
</style>
