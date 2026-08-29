<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Edit3, Plus, RefreshCw, Search, UserCog } from 'lucide-vue-next';
import { createOrgStaffApi, getOrgStaffPageApi, updateOrgStaffApi } from '@/api/staff';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { useAuthStore } from '@/stores/auth';
import type { OrgStaff, OrgStaffCreatePayload, OrgStaffUpdatePayload } from '@/types/staff';

const authStore = useAuthStore();
const loading = ref(false);
const saving = ref(false);
const records = ref<OrgStaff[]>([]);
const total = ref(0);
const createVisible = ref(false);
const editVisible = ref(false);
const editing = ref<OrgStaff | null>(null);

const query = reactive({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  keyword: '',
  status: undefined as number | undefined
});

const createForm = reactive<OrgStaffCreatePayload>({
  organizationId: 0,
  accountType: 'phone',
  account: '',
  countryCode: '+86',
  roleType: 'staff'
});

const editForm = reactive<OrgStaffUpdatePayload>({
  roleType: 'staff',
  status: 1
});

function organizationReady() {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
}

async function loadData() {
  const organizationId = organizationReady();
  if (!organizationId) return;
  query.organizationId = organizationId;
  loading.value = true;
  try {
    const response = await getOrgStaffPageApi(query);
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
  void loadData();
}

function openCreate() {
  const organizationId = organizationReady();
  if (!organizationId) return;
  createForm.organizationId = organizationId;
  createForm.accountType = 'phone';
  createForm.account = '';
  createForm.countryCode = '+86';
  createForm.roleType = 'staff';
  createVisible.value = true;
}

async function submitCreate() {
  if (!createForm.account.trim()) {
    ElMessage.warning('请输入已注册用户的手机号或邮箱');
    return;
  }
  await ElMessageBox.confirm(`确认将账号“${createForm.account.trim()}”添加为${roleTypeText(createForm.roleType)}？`, '添加人员确认', {
    type: 'warning'
  });
  saving.value = true;
  try {
    await createOrgStaffApi(createForm);
    ElMessage.success('人员已添加');
    createVisible.value = false;
    await loadData();
  } finally {
    saving.value = false;
  }
}

function openEdit(row: OrgStaff) {
  editing.value = row;
  editForm.roleType = row.roleType;
  editForm.status = row.status;
  editVisible.value = true;
}

async function submitEdit() {
  if (!editing.value) return;
  await ElMessageBox.confirm(
    `确认将“${editing.value.username || editing.value.phone || editing.value.email || `用户 #${editing.value.userId}`}”更新为${roleTypeText(editForm.roleType)} / ${editForm.status === 1 ? '启用' : '停用'}？`,
    '保存人员信息',
    { type: 'warning' }
  );
  saving.value = true;
  try {
    await updateOrgStaffApi(editing.value.id, editForm);
    ElMessage.success('人员信息已更新');
    editVisible.value = false;
    await loadData();
  } finally {
    saving.value = false;
  }
}

function roleTypeText(roleType: string) {
  if (roleType === 'owner') return '创建人';
  if (roleType === 'admin') return '管理员';
  return '员工';
}

watch(
  () => authStore.currentOrganizationId,
  () => {
    query.pageNo = 1;
    void loadData();
  }
);

onMounted(loadData);
</script>

<template>
  <section class="page-surface staff-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Organization Staff</p>
        <h1>人员管理</h1>
        <p>管理可登录机构端的人员账号。创建人和管理员可以维护人员，普通员工不显示该入口。</p>
      </div>
      <div class="heading-actions">
        <el-button @click="loadData">
          <RefreshCw :size="15" />
          刷新
        </el-button>
        <el-button type="primary" @click="openCreate">
          <Plus :size="15" />
          添加人员
        </el-button>
      </div>
    </header>

    <div class="section-panel staff-panel">
      <div class="staff-panel__summary">
        <div class="summary-icon">
          <UserCog :size="24" />
        </div>
        <div>
          <strong>{{ total }}</strong>
          <span>当前机构人员</span>
        </div>
      </div>

      <div class="filter-row">
        <el-input v-model="query.keyword" clearable placeholder="搜索用户名、手机号、邮箱" style="width: 260px" @keyup.enter="search" />
        <el-select v-model="query.status" clearable placeholder="状态" style="width: 130px">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" plain @click="search">
          <Search :size="15" />
          查询
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" class="staff-table" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="账号" min-width="220">
          <template #default="{ row }">
            <strong>{{ row.username || `用户 #${row.userId}` }}</strong>
            <div class="muted">{{ row.phone || row.email || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag :type="row.roleType === 'owner' ? 'danger' : row.roleType === 'admin' ? 'warning' : 'info'">
              {{ row.roleTypeText }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assignedAt" label="分配时间" min-width="170" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit3" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :page-sizes="PAGE_SIZE_OPTIONS"
        layout="total, sizes, prev, pager, next"
        :total="total"
        class="pager"
        @change="loadData"
      />
    </div>

    <el-dialog v-model="createVisible" title="添加机构人员" width="520px">
      <el-form label-width="96px">
        <el-form-item label="账号类型">
          <el-radio-group v-model="createForm.accountType">
            <el-radio-button value="phone">手机号</el-radio-button>
            <el-radio-button value="email">邮箱</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账号">
          <el-input v-model="createForm.account" placeholder="请输入已注册用户的手机号或邮箱" />
        </el-form-item>
        <el-form-item v-if="createForm.accountType === 'phone'" label="国家区号">
          <el-input v-model="createForm.countryCode" style="width: 140px" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="createForm.roleType" style="width: 180px">
            <el-option label="管理员" value="admin" />
            <el-option label="员工" value="staff" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑机构人员" width="480px">
      <el-form label-width="86px">
        <el-form-item label="账号">
          <span>{{ editing?.username || editing?.phone || editing?.email || '-' }}</span>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="editForm.roleType" style="width: 180px">
            <el-option label="创建人" value="owner" />
            <el-option label="管理员" value="admin" />
            <el-option label="员工" value="staff" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="editForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.staff-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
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

.heading-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.staff-panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  padding: 18px;
}

.staff-panel__summary {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 14px;
  border-radius: 8px;
  background: #f8fafc;
}

.summary-icon {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 10px;
  background: #eff6ff;
  color: #1d4ed8;
}

.staff-panel__summary strong,
.staff-panel__summary span {
  display: block;
}

.staff-panel__summary strong {
  color: #0f172a;
  font-size: 22px;
  line-height: 26px;
}

.staff-panel__summary span,
.muted {
  margin: 0;
  color: #64748b;
  font-size: 13px;
}

.filter-row {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
  flex-shrink: 0;
}

.staff-table {
  flex: 1;
  min-height: 0;
}

.pager {
  flex-shrink: 0;
  margin-top: 14px;
  justify-content: flex-end;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

@media (max-width: 760px) {
  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
