<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { ArrowDown, Edit, SwitchButton, View } from '@element-plus/icons-vue';
import { pageOrganizations, updateOrganization, updateOrganizationStatus } from '@/api/platform';
import type { PlatformOrganization } from '@/types/platform';

const loading = ref(false);
const records = ref<PlatformOrganization[]>([]);
const total = ref(0);
const editVisible = ref(false);
const detailVisible = ref(false);
const editingId = ref<number | null>(null);
const current = ref<PlatformOrganization | null>(null);

const query = reactive({
  pageNo: 1,
  pageSize: 10,
  keyword: '',
  status: undefined as number | undefined
});

const form = reactive<Partial<PlatformOrganization>>({
  name: '',
  type: '',
  licenseCode: '',
  contactName: '',
  contactPhone: '',
  contactEmail: '',
  province: '',
  city: '',
  address: '',
  introduction: ''
});

async function loadData() {
  loading.value = true;
  try {
    const response = await pageOrganizations(query);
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

function openEdit(row: PlatformOrganization) {
  editingId.value = row.id;
  current.value = row;
  Object.assign(form, row);
  editVisible.value = true;
}

function openDetail(row: PlatformOrganization) {
  current.value = row;
  detailVisible.value = true;
}

async function submitEdit() {
  if (!editingId.value) return;
  await ElMessageBox.confirm(`确认保存机构“${form.name || ''}”的资料修改？`, '保存确认', { type: 'warning' });
  await updateOrganization(editingId.value, form);
  ElMessage.success('机构信息已更新');
  editVisible.value = false;
  detailVisible.value = false;
  await loadData();
}

async function changeStatus(row: PlatformOrganization, status: number) {
  await ElMessageBox.confirm(`确认将机构“${row.name}”状态调整为${organizationStatusText(status)}？`, '状态确认', {
    type: status === 1 ? 'success' : 'warning'
  });
  await updateOrganizationStatus(row.id, status);
  ElMessage.success('机构状态已更新');
  detailVisible.value = false;
  await loadData();
}

function fullAddress(row?: PlatformOrganization | null) {
  if (!row) return '-';
  return [row.province, row.city, row.address].filter(Boolean).join('') || '-';
}

function organizationStatusText(status: number) {
  if (status === 1) return '启用';
  if (status === 2) return '禁用';
  return '待审核';
}

function statusTagType(status?: number) {
  if (status === 1) return 'success';
  if (status === 0) return 'warning';
  return 'info';
}

onMounted(loadData);
</script>

<template>
  <div class="platform-list-page">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="query.keyword" clearable placeholder="搜索机构、联系人、电话、城市" style="width: 300px" @keyup.enter="search" />
        <el-select v-model="query.status" clearable placeholder="状态" style="width: 140px">
          <el-option label="待审核" :value="0" />
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>

    <section class="table-shell">
      <el-table v-loading="loading" :data="records" height="100%" stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="机构名称" min-width="190" show-overflow-tooltip />
      <el-table-column prop="type" label="类型" width="90" show-overflow-tooltip />
      <el-table-column label="联系人" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          <strong>{{ row.contactName || '-' }}</strong>
          <div style="color: #64748b; font-size: 12px">{{ row.contactPhone || '-' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="地址" min-width="210" show-overflow-tooltip>
        <template #default="{ row }">{{ [row.province, row.city, row.address].filter(Boolean).join('') || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="86">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : row.status === 0 ? 'warning' : 'info'">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="140" show-overflow-tooltip />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-dropdown trigger="click">
              <el-button link type="primary">
                状态
                <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status !== 1" :icon="SwitchButton" @click="changeStatus(row, 1)">启用</el-dropdown-item>
                  <el-dropdown-item v-if="row.status !== 2" :icon="SwitchButton" @click="changeStatus(row, 2)">禁用</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
      <template #empty>
        <div class="platform-empty-hint">
          <el-empty description="暂无机构数据" />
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

    <el-dialog v-model="editVisible" title="编辑机构信息" width="720px">
      <el-form label-width="96px">
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="机构名称"><el-input v-model="form.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="机构类型"><el-input v-model="form.type" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="资质编号"><el-input v-model="form.licenseCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="form.contactName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="form.contactPhone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系邮箱"><el-input v-model="form.contactEmail" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="省份"><el-input v-model="form.province" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="城市"><el-input v-model="form.city" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="详细地址"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="机构简介"><el-input v-model="form.introduction" type="textarea" :rows="5" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="机构详情" size="680px" destroy-on-close>
      <div v-if="current" class="detail-drawer">
        <section class="detail-section org-summary">
          <div>
            <h3>{{ current.name }}</h3>
            <p>{{ current.type || '未填写机构类型' }}</p>
          </div>
          <el-tag :type="statusTagType(current.status)">{{ current.statusText }}</el-tag>
        </section>

        <section class="detail-section">
          <h4>基础信息</h4>
          <div class="detail-grid">
            <div>
              <span>机构ID</span>
              <strong>{{ current.id }}</strong>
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
              <span>创建时间</span>
              <strong>{{ current.createdAt || '-' }}</strong>
            </div>
            <div>
              <span>更新时间</span>
              <strong>{{ current.updatedAt || '-' }}</strong>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <h4>机构简介</h4>
          <p class="detail-text">{{ current.introduction || '暂未填写机构简介' }}</p>
        </section>

        <div class="drawer-actions">
          <el-button type="primary" :icon="Edit" @click="openEdit(current)">编辑资料</el-button>
          <el-button v-if="current.status !== 1" type="success" @click="changeStatus(current, 1)">启用</el-button>
          <el-button v-if="current.status !== 2" type="warning" @click="changeStatus(current, 2)">禁用</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.detail-drawer {
  display: grid;
  gap: 16px;
}

.detail-section {
  padding: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
}

.org-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.org-summary h3,
.org-summary p,
.detail-section h4 {
  margin: 0;
}

.org-summary p {
  margin-top: 5px;
  color: #64748b;
  font-size: 13px;
}

.detail-section h4 {
  margin-bottom: 12px;
  color: #172033;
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
  word-break: break-all;
}

.detail-text {
  margin: 0;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.drawer-actions {
  position: sticky;
  bottom: 0;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 14px;
  background: #fff;
}
</style>
