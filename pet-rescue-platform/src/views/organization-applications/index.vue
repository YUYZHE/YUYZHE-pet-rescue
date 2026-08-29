<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Check, Close, Document, View } from '@element-plus/icons-vue';
import { pageOrganizationApplications, reviewOrganizationApplication } from '@/api/platform';
import type { OrganizationApplication } from '@/types/platform';

const loading = ref(false);
const records = ref<OrganizationApplication[]>([]);
const total = ref(0);
const reviewVisible = ref(false);
const detailVisible = ref(false);
const current = ref<OrganizationApplication | null>(null);

const query = reactive({
  pageNo: 1,
  pageSize: 10,
  keyword: '',
  status: 0 as number | undefined
});

const reviewForm = reactive({
  status: 1,
  targetOrganizationId: undefined as number | undefined,
  reviewRemark: ''
});

async function loadData() {
  loading.value = true;
  try {
    const response = await pageOrganizationApplications(query);
    records.value = response.data.records;
    total.value = response.data.total;
  } catch {
    records.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

function search() {
  query.pageNo = 1;
  loadData();
}

function openReview(row: OrganizationApplication, status: number) {
  current.value = row;
  reviewForm.status = status;
  reviewForm.targetOrganizationId = row.targetOrganizationId;
  reviewForm.reviewRemark = '';
  reviewVisible.value = true;
}

async function submitReview() {
  if (!current.value) return;
  if (reviewForm.status === 2 && !reviewForm.reviewRemark.trim()) {
    ElMessage.warning('拒绝申请时请填写拒绝原因');
    return;
  }
  if (current.value.applicationType === 'bind_existing' && reviewForm.status === 1 && !reviewForm.targetOrganizationId) {
    ElMessage.warning('绑定已有机构时请填写目标机构ID');
    return;
  }
  await ElMessageBox.confirm(
    reviewForm.status === 1
      ? `确认通过“${current.value.organizationName}”的入驻申请？`
      : `确认拒绝“${current.value.organizationName}”的入驻申请？`,
    '审核确认',
    { type: reviewForm.status === 1 ? 'success' : 'warning' }
  );
  await reviewOrganizationApplication(current.value.id, {
    status: reviewForm.status,
    targetOrganizationId: reviewForm.targetOrganizationId,
    reviewRemark: reviewForm.reviewRemark.trim()
  });
  ElMessage.success('审核已提交');
  reviewVisible.value = false;
  detailVisible.value = false;
  await loadData();
}

function openDetail(row: OrganizationApplication) {
  current.value = row;
  detailVisible.value = true;
}

function applicationTypeText(type: string) {
  return type === 'new_org' ? '新建机构' : '绑定已有机构';
}

function fullAddress(row?: OrganizationApplication | null) {
  if (!row) return '-';
  return [row.province, row.city, row.address].filter(Boolean).join('') || '-';
}

function coordinateText(row?: OrganizationApplication | null) {
  if (row?.latitude == null || row?.longitude == null) return '-';
  return `${row.latitude}, ${row.longitude}`;
}

function previewUrl(objectName: string) {
  const baseUrl = 'http://localhost:8080/api';
  return `${baseUrl}/file/preview?objectName=${encodeURIComponent(objectName)}&hours=24`;
}

function fileName(objectName: string) {
  return objectName.split('/').pop() || objectName;
}

onMounted(loadData);
</script>

<template>
  <div class="platform-list-page">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="query.keyword" clearable placeholder="搜索机构、联系人、电话" style="width: 280px" @keyup.enter="search" />
        <el-select v-model="query.status" clearable placeholder="状态" style="width: 140px">
          <el-option label="待审核" :value="0" />
          <el-option label="已通过" :value="1" />
          <el-option label="已拒绝" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>

    <section class="table-shell">
      <el-table v-loading="loading" :data="records" height="100%" stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="申请机构" min-width="210" show-overflow-tooltip>
        <template #default="{ row }">
          <strong>{{ row.organizationName }}</strong>
          <div style="color: #64748b; font-size: 12px">{{ applicationTypeText(row.applicationType) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="联系人" min-width="145" show-overflow-tooltip>
        <template #default="{ row }">
          <strong>{{ row.contactName || '-' }}</strong>
          <div style="color: #64748b; font-size: 12px">{{ row.contactPhone || '-' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="地区" min-width="130" show-overflow-tooltip>
        <template #default="{ row }">{{ [row.province, row.city].filter(Boolean).join(' / ') || '-' }}</template>
      </el-table-column>
      <el-table-column label="资质材料" width="90">
        <template #default="{ row }">
          <el-tag :type="row.proofFiles?.length ? 'success' : 'info'" size="small">
            {{ row.proofFiles?.length || 0 }} 份
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="86">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'info'">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="提交时间" min-width="140" show-overflow-tooltip />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 0" link type="success" :icon="Check" @click="openReview(row, 1)">通过</el-button>
            <el-button v-if="row.status === 0" link type="danger" :icon="Close" @click="openReview(row, 2)">拒绝</el-button>
          </div>
        </template>
      </el-table-column>
      <template #empty>
        <div class="platform-empty-hint">
          <el-empty description="暂无入驻申请" />
        </div>
      </template>
    </el-table>
    </section>

    <el-pagination
      v-model:current-page="query.pageNo"
      v-model:page-size="query.pageSize"
      class="platform-pagination"
      layout="total, sizes, prev, pager, next"
      :total="total"
      @change="loadData"
    />

    <el-dialog v-model="reviewVisible" :title="reviewForm.status === 1 ? '通过申请' : '拒绝申请'" width="520px">
      <el-form label-width="110px">
        <el-form-item label="申请机构">
          <span>{{ current?.organizationName }}</span>
        </el-form-item>
        <el-form-item label="申请类型">
          <span>{{ current ? applicationTypeText(current.applicationType) : '-' }}</span>
        </el-form-item>
        <el-form-item v-if="current?.applicationType === 'bind_existing' && reviewForm.status === 1" label="目标机构ID">
          <el-input-number v-model="reviewForm.targetOrganizationId" :min="1" style="width: 180px" />
        </el-form-item>
        <el-form-item :label="reviewForm.status === 1 ? '审核备注' : '拒绝原因'">
          <el-input
            v-model="reviewForm.reviewRemark"
            type="textarea"
            :rows="4"
            :placeholder="reviewForm.status === 1 ? '可填写通过说明' : '请填写拒绝原因，用户端会看到该内容'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button :type="reviewForm.status === 1 ? 'primary' : 'danger'" @click="submitReview">提交</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="入驻申请详情" size="680px" destroy-on-close>
      <div v-if="current" class="detail-drawer">
        <section class="detail-section">
          <div class="detail-title">
            <h3>{{ current.organizationName }}</h3>
            <el-tag :type="current.status === 0 ? 'warning' : current.status === 1 ? 'success' : 'info'">
              {{ current.statusText }}
            </el-tag>
          </div>
          <div class="detail-grid">
            <div>
              <span>申请类型</span>
              <strong>{{ applicationTypeText(current.applicationType) }}</strong>
            </div>
            <div>
              <span>目标机构ID</span>
              <strong>{{ current.targetOrganizationId || '-' }}</strong>
            </div>
            <div>
              <span>提交时间</span>
              <strong>{{ current.createdAt || '-' }}</strong>
            </div>
            <div>
              <span>申请人ID</span>
              <strong>{{ current.applicantUserId }}</strong>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <h4>机构信息</h4>
          <div class="detail-grid">
            <div>
              <span>机构类型</span>
              <strong>{{ current.organizationType || '-' }}</strong>
            </div>
            <div>
              <span>资质编号</span>
              <strong>{{ current.licenseCode || '-' }}</strong>
            </div>
            <div>
              <span>联系人</span>
              <strong>{{ current.contactName || '-' }}</strong>
            </div>
            <div>
              <span>联系电话</span>
              <strong>{{ current.contactPhone || '-' }}</strong>
            </div>
            <div>
              <span>联系邮箱</span>
              <strong>{{ current.contactEmail || '-' }}</strong>
            </div>
            <div>
              <span>地址</span>
              <strong>{{ fullAddress(current) }}</strong>
            </div>
            <div>
              <span>定位坐标</span>
              <strong>{{ coordinateText(current) }}</strong>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <h4>申请说明</h4>
          <p class="detail-text">{{ current.reason || '未填写申请说明' }}</p>
          <h4>机构简介</h4>
          <p class="detail-text">{{ current.introduction || '未填写机构简介' }}</p>
        </section>

        <section class="detail-section">
          <h4>资质材料</h4>
          <div v-if="current.proofFiles?.length" class="proof-list">
            <a v-for="file in current.proofFiles" :key="file" :href="previewUrl(file)" target="_blank" rel="noreferrer">
              <el-icon><Document /></el-icon>
              <span>{{ fileName(file) }}</span>
            </a>
          </div>
          <el-empty v-else description="暂未上传资质材料" :image-size="80" />
        </section>

        <section v-if="current.reviewRemark || current.reviewedAt" class="detail-section">
          <h4>审核结果</h4>
          <div class="detail-grid">
            <div>
              <span>审核时间</span>
              <strong>{{ current.reviewedAt || '-' }}</strong>
            </div>
            <div>
              <span>审核人ID</span>
              <strong>{{ current.reviewerUserId || '-' }}</strong>
            </div>
          </div>
          <p class="detail-text">{{ current.reviewRemark || '未填写审核备注' }}</p>
        </section>

        <div v-if="current.status === 0" class="drawer-actions">
          <el-button type="success" :icon="Check" @click="openReview(current, 1)">通过申请</el-button>
          <el-button type="danger" :icon="Close" @click="openReview(current, 2)">拒绝申请</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.detail-drawer {
  display: grid;
  gap: 16px;
  color: #334155;
}

.detail-section {
  padding: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
}

.detail-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.detail-title h3,
.detail-section h4 {
  margin: 0;
  color: #172033;
}

.detail-section h4 {
  margin-bottom: 10px;
  font-size: 15px;
}

.detail-section h4:not(:first-child) {
  margin-top: 16px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.detail-grid span {
  display: block;
  margin-bottom: 5px;
  color: #64748b;
  font-size: 12px;
}

.detail-grid strong {
  color: #1f2937;
  font-size: 14px;
  font-weight: 600;
  word-break: break-all;
}

.detail-text {
  margin: 0;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.proof-list {
  display: grid;
  gap: 10px;
}

.proof-list a {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  color: #2f80ed;
  text-decoration: none;
  background: #f8fafc;
}

.drawer-actions {
  position: sticky;
  bottom: 0;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 14px 0 0;
  background: #fff;
}
</style>
