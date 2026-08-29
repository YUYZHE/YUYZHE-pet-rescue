<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { ArrowDown, Edit, Lock, SwitchButton, User, View } from '@element-plus/icons-vue';
import { pageUsers, updateUserRoles, updateUserStatus } from '@/api/platform';
import type { PlatformUser } from '@/types/platform';

const loading = ref(false);
const records = ref<PlatformUser[]>([]);
const total = ref(0);
const roleDialogVisible = ref(false);
const detailVisible = ref(false);
const currentUser = ref<PlatformUser | null>(null);
const selectedRoles = ref<string[]>([]);

const query = reactive({
  pageNo: 1,
  pageSize: 10,
  keyword: '',
  status: undefined as number | undefined,
  roleCode: ''
});

const roleOptions = [
  { label: '平台管理员', value: 'platform_admin' },
  { label: '机构管理员', value: 'org_admin' },
  { label: '普通用户', value: 'adopter' },
  { label: '志愿者', value: 'volunteer' }
];

async function loadData() {
  loading.value = true;
  try {
    const response = await pageUsers(query);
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

async function changeStatus(row: PlatformUser, status: number) {
  await ElMessageBox.confirm(`确认将用户“${row.realName || row.username}”状态调整为${statusText(status)}？`, '状态确认', {
    type: status === 1 ? 'success' : 'warning'
  });
  await updateUserStatus(row.id, status);
  ElMessage.success('用户状态已更新');
  detailVisible.value = false;
  await loadData();
}

function openRoleDialog(row: PlatformUser) {
  currentUser.value = row;
  selectedRoles.value = [...row.roleCodes];
  roleDialogVisible.value = true;
}

function openDetail(row: PlatformUser) {
  currentUser.value = row;
  detailVisible.value = true;
}

async function submitRoles() {
  if (!currentUser.value) return;
  await ElMessageBox.confirm(`确认保存用户“${currentUser.value.realName || currentUser.value.username}”的角色调整？`, '角色确认', {
    type: 'warning'
  });
  await updateUserRoles(currentUser.value.id, selectedRoles.value);
  ElMessage.success('用户角色已更新');
  roleDialogVisible.value = false;
  detailVisible.value = false;
  await loadData();
}

function statusText(status: number) {
  if (status === 1) return '正常';
  if (status === 2) return '锁定';
  return '禁用';
}

function statusTagType(status?: number) {
  if (status === 1) return 'success';
  if (status === 2) return 'danger';
  return 'warning';
}

onMounted(loadData);
</script>

<template>
  <div class="platform-list-page">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="query.keyword" clearable placeholder="搜索用户名、手机号、邮箱" style="width: 260px" @keyup.enter="search" />
        <el-select v-model="query.status" clearable placeholder="状态" style="width: 140px">
          <el-option label="禁用" :value="0" />
          <el-option label="正常" :value="1" />
          <el-option label="锁定" :value="2" />
        </el-select>
        <el-select v-model="query.roleCode" clearable placeholder="角色" style="width: 150px">
          <el-option v-for="item in roleOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>

    <section class="table-shell">
      <el-table v-loading="loading" :data="records" height="100%" stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="用户" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          <strong>{{ row.realName || row.username }}</strong>
          <div style="color: #64748b; font-size: 12px">{{ row.username }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" min-width="130" show-overflow-tooltip />
      <el-table-column prop="email" label="邮箱" min-width="170" show-overflow-tooltip />
      <el-table-column label="角色" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <el-tag v-for="role in row.roleNames" :key="role" size="small" style="margin-right: 6px">{{ role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="86">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" min-width="140" show-overflow-tooltip />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" :icon="Edit" @click="openRoleDialog(row)">角色</el-button>
            <el-dropdown trigger="click">
              <el-button link type="primary">
                状态
                <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status !== 1" :icon="SwitchButton" @click="changeStatus(row, 1)">启用</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 1" :icon="SwitchButton" @click="changeStatus(row, 0)">禁用</el-dropdown-item>
                  <el-dropdown-item v-if="row.status !== 2" :icon="Lock" @click="changeStatus(row, 2)">锁定</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
      <template #empty>
        <div class="platform-empty-hint">
          <el-empty description="暂无用户数据" />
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

    <el-dialog v-model="roleDialogVisible" title="调整用户角色" width="420px">
      <el-checkbox-group v-model="selectedRoles">
        <el-checkbox v-for="item in roleOptions" :key="item.value" :label="item.value">{{ item.label }}</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRoles">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="用户详情" size="620px" destroy-on-close>
      <div v-if="currentUser" class="detail-drawer">
        <section class="detail-section user-summary">
          <div class="avatar-box">
            <el-avatar :size="56" :src="currentUser.avatar">
              <el-icon><User /></el-icon>
            </el-avatar>
            <div>
              <h3>{{ currentUser.realName || currentUser.username }}</h3>
              <p>{{ currentUser.username }}</p>
            </div>
          </div>
          <el-tag :type="statusTagType(currentUser.status)">{{ currentUser.statusText }}</el-tag>
        </section>

        <section class="detail-section">
          <h4>账号信息</h4>
          <div class="detail-grid">
            <div>
              <span>用户ID</span>
              <strong>{{ currentUser.id }}</strong>
            </div>
            <div>
              <span>注册来源</span>
              <strong>{{ currentUser.registeredFrom || '-' }}</strong>
            </div>
            <div>
              <span>手机号</span>
              <strong>{{ currentUser.phone || '-' }}</strong>
            </div>
            <div>
              <span>邮箱</span>
              <strong>{{ currentUser.email || '-' }}</strong>
            </div>
            <div>
              <span>注册时间</span>
              <strong>{{ currentUser.createdAt || '-' }}</strong>
            </div>
            <div>
              <span>最后登录</span>
              <strong>{{ currentUser.lastLoginAt || '-' }}</strong>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <h4>角色身份</h4>
          <div class="role-list">
            <el-tag v-for="role in currentUser.roleNames" :key="role" type="primary">{{ role }}</el-tag>
            <el-empty v-if="!currentUser.roleNames.length" description="暂无角色" :image-size="80" />
          </div>
        </section>

        <div class="drawer-actions">
          <el-button type="primary" :icon="Edit" @click="openRoleDialog(currentUser)">调整角色</el-button>
          <el-button v-if="currentUser.status !== 1" type="success" @click="changeStatus(currentUser, 1)">启用</el-button>
          <el-button v-if="currentUser.status === 1" type="warning" @click="changeStatus(currentUser, 0)">禁用</el-button>
          <el-button v-if="currentUser.status !== 2" type="danger" @click="changeStatus(currentUser, 2)">锁定</el-button>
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

.user-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.avatar-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar-box h3,
.detail-section h4,
.avatar-box p {
  margin: 0;
}

.avatar-box p {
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

.role-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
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
