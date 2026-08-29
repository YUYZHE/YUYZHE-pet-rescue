<script setup lang="ts">
import { computed, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { CheckCircle2, Edit3, RefreshCw, Search, UserRoundCheck, XCircle } from 'lucide-vue-next';
import {
  auditVolunteerApplicationApi,
  getVolunteerApplicationPageApi,
  getVolunteerMemberPageApi,
  updateVolunteerMemberApi
} from '@/api/volunteer';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { useAuthStore } from '@/stores/auth';
import type { PageResult } from '@/types/api';
import type {
  VolunteerApplicationPageQuery,
  VolunteerApplicationRecord,
  VolunteerMember,
  VolunteerMemberPageQuery,
  VolunteerUpdatePayload
} from '@/types/volunteer';

type ActiveTab = 'applications' | 'members';

const authStore = useAuthStore();
const activeTab = ref<ActiveTab>('applications');
const applicationLoading = ref(false);
const memberLoading = ref(false);
const applicationList = shallowRef<VolunteerApplicationRecord[]>([]);
const memberList = shallowRef<VolunteerMember[]>([]);
const applicationTotal = ref(0);
const memberTotal = ref(0);
const editVisible = ref(false);
const editSaving = ref(false);
const editingMember = ref<VolunteerMember | null>(null);
const editForm = reactive<VolunteerUpdatePayload>({
  organizationId: 0,
  roleName: '',
  totalHours: 0,
  status: 0
});

const applicationQuery = reactive<VolunteerApplicationPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  status: 0,
  keyword: undefined
});

const memberQuery = reactive<VolunteerMemberPageQuery>({
  organizationId: authStore.currentOrganizationId || undefined,
  pageNo: 1,
  pageSize: DEFAULT_PAGE_SIZE,
  status: undefined,
  keyword: undefined
});

const applicationStatusTabs = [
  { label: '全部', value: undefined },
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '未通过', value: 2 }
];

const memberStatusTabs = [
  { label: '全部', value: undefined },
  { label: '服务中', value: 0 },
  { label: '已退出', value: 1 }
];

const pendingCount = computed(() => applicationList.value.filter((item) => item.status === 0).length);
const activeMemberCount = computed(() => memberList.value.filter((item) => item.status === 0).length);

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const syncOrganization = () => {
  applicationQuery.organizationId = authStore.currentOrganizationId || undefined;
  memberQuery.organizationId = authStore.currentOrganizationId || undefined;
};

const fetchApplications = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  applicationQuery.organizationId = organizationId;
  applicationLoading.value = true;
  try {
    const res = await getVolunteerApplicationPageApi(applicationQuery);
    const page = res.data as unknown as PageResult<VolunteerApplicationRecord>;
    applicationList.value = page.records || [];
    applicationTotal.value = page.total || 0;
  } finally {
    applicationLoading.value = false;
  }
};

const fetchMembers = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  memberQuery.organizationId = organizationId;
  memberLoading.value = true;
  try {
    const res = await getVolunteerMemberPageApi(memberQuery);
    const page = res.data as unknown as PageResult<VolunteerMember>;
    memberList.value = page.records || [];
    memberTotal.value = page.total || 0;
  } finally {
    memberLoading.value = false;
  }
};

const refreshAll = async () => {
  await Promise.all([fetchApplications(), fetchMembers()]);
};

const changeApplicationStatus = (status: number | undefined) => {
  applicationQuery.status = status;
  applicationQuery.pageNo = 1;
  void fetchApplications();
};

const changeMemberStatus = (status: number | undefined) => {
  memberQuery.status = status;
  memberQuery.pageNo = 1;
  void fetchMembers();
};

const searchApplications = () => {
  applicationQuery.pageNo = 1;
  void fetchApplications();
};

const searchMembers = () => {
  memberQuery.pageNo = 1;
  void fetchMembers();
};

const changeApplicationPage = (pageNo: number) => {
  applicationQuery.pageNo = pageNo;
  void fetchApplications();
};

const changeApplicationSize = (pageSize: number) => {
  applicationQuery.pageSize = pageSize;
  applicationQuery.pageNo = 1;
  void fetchApplications();
};

const changeMemberPage = (pageNo: number) => {
  memberQuery.pageNo = pageNo;
  void fetchMembers();
};

const changeMemberSize = (pageSize: number) => {
  memberQuery.pageSize = pageSize;
  memberQuery.pageNo = 1;
  void fetchMembers();
};

const auditApplication = async (row: VolunteerApplicationRecord, status: number) => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  const actionText = status === 1 ? '通过' : '拒绝';
  await ElMessageBox.confirm(`确认${actionText} ${applicantName(row)} 的志愿者申请？`, '审核确认', {
    type: status === 1 ? 'success' : 'warning',
    confirmButtonText: actionText,
    cancelButtonText: '取消'
  });
  await auditVolunteerApplicationApi(row.id, { organizationId, status });
  ElMessage.success(`已${actionText}申请`);
  await refreshAll();
};

const openEdit = (row: VolunteerMember) => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  editingMember.value = row;
  editForm.organizationId = organizationId;
  editForm.roleName = row.roleName || '机构志愿者';
  editForm.totalHours = row.totalHours || 0;
  editForm.status = row.status;
  editVisible.value = true;
};

const saveMember = async () => {
  if (!editingMember.value) return;
  if ((editForm.totalHours || 0) < 0) {
    ElMessage.warning('累计服务时长不能小于0');
    return;
  }
  editSaving.value = true;
  try {
    await updateVolunteerMemberApi(editingMember.value.id, {
      organizationId: editForm.organizationId,
      roleName: editForm.roleName?.trim(),
      totalHours: editForm.totalHours,
      status: editForm.status
    });
    ElMessage.success('志愿者成员已更新');
    editVisible.value = false;
    await fetchMembers();
  } finally {
    editSaving.value = false;
  }
};

const formatDate = (value: string | null | undefined) => value ? value.replace('T', ' ').slice(0, 16) : '—';
const applicantName = (row: VolunteerApplicationRecord | VolunteerMember) => {
  return row.realName || row.username || row.phone || `用户 #${row.userId}`;
};
const contactText = (row: VolunteerApplicationRecord | VolunteerMember) => {
  return row.phone || row.email || '未填写联系方式';
};
const profileText = (row: VolunteerApplicationRecord | VolunteerMember) => {
  return [row.city, row.occupation].filter(Boolean).join(' · ') || '资料未完善';
};
const applicationTagType = (status: number): 'success' | 'warning' | 'danger' | 'info' => {
  if (status === 0) return 'warning';
  if (status === 1) return 'success';
  if (status === 2) return 'danger';
  return 'info';
};
const memberTagType = (status: number): 'success' | 'info' => status === 0 ? 'success' : 'info';

onMounted(refreshAll);

watch(
  () => authStore.currentOrganizationId,
  () => {
    syncOrganization();
    applicationQuery.pageNo = 1;
    memberQuery.pageNo = 1;
    void refreshAll();
  }
);
</script>

<template>
  <div class="page-surface volunteer-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Volunteer Operations</p>
        <h1>志愿者管理</h1>
        <p>处理用户志愿者申请，维护本机构志愿者身份、角色与服务记录。</p>
      </div>
      <div class="page-heading__meta">
        <span>待审核</span>
        <strong>{{ pendingCount }}</strong>
        <span class="meta-divider" />
        <span>服务中</span>
        <strong>{{ activeMemberCount }}</strong>
      </div>
    </header>

    <div class="module-tabs" aria-label="志愿者模块">
      <button type="button" :class="{ active: activeTab === 'applications' }" @click="activeTab = 'applications'">
        申请审核
      </button>
      <button type="button" :class="{ active: activeTab === 'members' }" @click="activeTab = 'members'">
        成员管理
      </button>
    </div>

    <section v-show="activeTab === 'applications'" class="section-panel table-panel">
      <div class="status-tabs status-tabs--inside" aria-label="申请状态筛选">
        <button
          v-for="tab in applicationStatusTabs"
          :key="tab.label"
          class="status-tab"
          :class="{ active: applicationQuery.status === tab.value }"
          type="button"
          @click="changeApplicationStatus(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input
            v-model="applicationQuery.keyword"
            placeholder="搜索姓名 / 手机 / 城市 / 申请理由"
            clearable
            class="keyword-input"
            @keyup.enter="searchApplications"
            @clear="searchApplications"
          >
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-button type="primary" plain @click="searchApplications">搜索</el-button>
        </div>
        <el-button :loading="applicationLoading" @click="fetchApplications">
          <RefreshCw :size="15" />
          刷新
        </el-button>
      </div>

      <div class="table-body">
        <el-table
          v-loading="applicationLoading"
          :data="applicationList"
          height="100%"
          row-key="id"
          class="volunteer-table"
          empty-text="暂无志愿者申请"
        >
          <el-table-column label="申请人" min-width="190">
            <template #default="{ row }">
              <div class="person-cell">
                <span class="person-avatar">{{ applicantName(row).charAt(0) }}</span>
                <div>
                  <strong>{{ applicantName(row) }}</strong>
                  <span>{{ contactText(row) }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="资料" min-width="140">
            <template #default="{ row }">
              <span class="muted-text">{{ profileText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="申请理由" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">
              <span>{{ row.reason || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="104">
            <template #default="{ row }">
              <el-tag :type="applicationTagType(row.status)" size="small" round>
                {{ row.statusText || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="申请时间" width="150">
            <template #default="{ row }">
              <span class="table-date">{{ formatDate(row.applyAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="176" align="center" fixed="right">
            <template #default="{ row }">
              <div class="action-cell">
                <template v-if="row.status === 0">
                <el-button class="table-action" text type="success" @click="auditApplication(row, 1)">
                  <CheckCircle2 :size="14" />
                  通过
                </el-button>
                <el-button class="table-action" text type="danger" @click="auditApplication(row, 2)">
                  <XCircle :size="14" />
                  拒绝
                </el-button>
              </template>
                <span v-else class="muted-text">已处理</span>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <div class="empty-state">
              <UserRoundCheck :size="38" />
              <p>暂无志愿者申请</p>
            </div>
          </template>
        </el-table>
      </div>

      <div class="table-panel__foot">
        <el-pagination
          v-model:current-page="applicationQuery.pageNo"
          v-model:page-size="applicationQuery.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          :total="applicationTotal"
          layout="total,sizes,prev,pager,next"
          background
          @current-change="changeApplicationPage"
          @size-change="changeApplicationSize"
        />
      </div>
    </section>

    <section v-show="activeTab === 'members'" class="section-panel table-panel">
      <div class="status-tabs status-tabs--inside" aria-label="成员状态筛选">
        <button
          v-for="tab in memberStatusTabs"
          :key="tab.label"
          class="status-tab"
          :class="{ active: memberQuery.status === tab.value }"
          type="button"
          @click="changeMemberStatus(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input
            v-model="memberQuery.keyword"
            placeholder="搜索姓名 / 手机 / 角色 / 城市"
            clearable
            class="keyword-input"
            @keyup.enter="searchMembers"
            @clear="searchMembers"
          >
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-button type="primary" plain @click="searchMembers">搜索</el-button>
        </div>
        <el-button :loading="memberLoading" @click="fetchMembers">
          <RefreshCw :size="15" />
          刷新
        </el-button>
      </div>

      <div class="table-body">
        <el-table
          v-loading="memberLoading"
          :data="memberList"
          height="100%"
          row-key="id"
          class="volunteer-table"
          empty-text="暂无志愿者成员"
        >
          <el-table-column label="成员" min-width="210">
            <template #default="{ row }">
              <div class="person-cell">
                <span class="person-avatar is-member"><UserRoundCheck :size="15" /></span>
                <div>
                  <strong>{{ applicantName(row) }}</strong>
                  <span>{{ contactText(row) }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="资料" min-width="150">
            <template #default="{ row }">
              <span class="muted-text">{{ profileText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="角色" min-width="150">
            <template #default="{ row }">
              <strong class="role-name">{{ row.roleName || '机构志愿者' }}</strong>
            </template>
          </el-table-column>
          <el-table-column label="服务时长" width="112" align="center">
            <template #default="{ row }">
              <span class="hours-pill">{{ row.totalHours || 0 }}h</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="104">
            <template #default="{ row }">
              <el-tag :type="memberTagType(row.status)" size="small" round>
                {{ row.statusText || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="加入时间" width="150">
            <template #default="{ row }">
              <span class="table-date">{{ formatDate(row.joinedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center" fixed="right">
            <template #default="{ row }">
              <div class="action-cell">
                <el-button class="table-action" text type="primary" @click="openEdit(row)">
                  <Edit3 :size="14" />
                  编辑
                </el-button>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <div class="empty-state">
              <UserRoundCheck :size="38" />
              <p>暂无志愿者成员</p>
            </div>
          </template>
        </el-table>
      </div>

      <div class="table-panel__foot">
        <el-pagination
          v-model:current-page="memberQuery.pageNo"
          v-model:page-size="memberQuery.pageSize"
          :page-sizes="PAGE_SIZE_OPTIONS"
          :total="memberTotal"
          layout="total,sizes,prev,pager,next"
          background
          @current-change="changeMemberPage"
          @size-change="changeMemberSize"
        />
      </div>
    </section>

    <el-dialog v-model="editVisible" title="编辑志愿者成员" width="420px">
      <el-form label-width="96px">
        <el-form-item label="成员">
          <span>{{ editingMember ? applicantName(editingMember) : '—' }}</span>
        </el-form-item>
        <el-form-item label="角色">
          <el-input v-model="editForm.roleName" maxlength="30" placeholder="如：机构志愿者" />
        </el-form-item>
        <el-form-item label="服务时长">
          <el-input-number v-model="editForm.totalHours" :min="0" :step="1" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="editForm.status" class="status-select">
            <el-option label="服务中" :value="0" />
            <el-option label="已退出" :value="1" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="saveMember">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.volunteer-page {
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
  min-width: 188px;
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

.module-tabs {
  display: inline-flex;
  align-self: flex-start;
  gap: 8px;
  flex-shrink: 0;
}

.module-tabs button,
.status-tab {
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: background-color 0.12s, border-color 0.12s, color 0.12s, box-shadow 0.12s;
}

.module-tabs button {
  height: 32px;
  padding: 0 14px;
}

.module-tabs button:hover,
.status-tab:hover {
  border-color: #cbd5e1;
  color: #334155;
}

.module-tabs button.active,
.status-tab.active {
  border-color: #1d4ed8;
  background: #eff6ff;
  color: #1d4ed8;
  box-shadow: 0 0 0 3px rgb(29 78 216 / 9%);
}

.table-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  flex-shrink: 0;
}

.status-tabs--inside {
  padding: 14px 16px 0;
}

.status-tab {
  height: 32px;
  padding: 0 14px;
}

.table-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #edf1f7;
  flex-shrink: 0;
}

.table-toolbar__left {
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

.volunteer-table {
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f6faff;
  --el-table-border-color: #edf1f7;
}

.volunteer-table :deep(.el-table__header th) {
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.volunteer-table :deep(.el-table__cell) {
  color: #334155;
  font-size: 13px;
}

.table-panel__foot {
  display: flex;
  justify-content: flex-end;
  padding: 10px 16px;
  border-top: 1px solid #edf1f7;
  flex-shrink: 0;
}

.person-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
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

.person-avatar.is-member {
  background: #ecfdf5;
  color: #059669;
}

.person-cell strong,
.role-name {
  display: block;
  color: #172033;
  font-size: 13px;
  line-height: 20px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.person-cell span,
.muted-text,
.table-date {
  color: #6b7280;
  font-size: 12px;
}

.hours-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 52px;
  height: 26px;
  border-radius: 6px;
  background: #fff7ed;
  color: #c2410c;
  font-size: 12px;
  font-weight: 800;
}

.action-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 0;
}

.table-action {
  min-width: 48px;
  padding: 0 6px;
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

.status-select {
  width: 100%;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

@media (max-width: 768px) {
  .volunteer-page {
    padding: 12px;
    gap: 12px;
  }

  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .page-heading__meta {
    justify-content: flex-start;
    min-width: 0;
  }

  .table-panel__head {
    align-items: stretch;
    flex-direction: column;
  }

  .table-toolbar__left,
  .keyword-input {
    width: 100%;
  }
}
</style>
