<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Building2, Edit3, RefreshCw, Save } from 'lucide-vue-next';
import { getOrganizationProfileApi, updateOrganizationApi } from '@/api/organization';
import { useAuthStore } from '@/stores/auth';
import type { OrganizationProfile, OrganizationUpdatePayload } from '@/types/organization';

const authStore = useAuthStore();
const loading = ref(false);
const saving = ref(false);
const editing = ref(false);
const profile = ref<OrganizationProfile | null>(null);

const canEdit = computed(() => authStore.canManageStaff);

const form = reactive<OrganizationUpdatePayload>({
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

const statusType = computed(() => {
  if (profile.value?.status === 1) return 'success';
  if (profile.value?.status === 0) return 'warning';
  return 'info';
});

function applyForm(data: OrganizationProfile) {
  form.name = data.name || '';
  form.type = data.type || '';
  form.licenseCode = data.licenseCode || '';
  form.contactName = data.contactName || '';
  form.contactPhone = data.contactPhone || '';
  form.contactEmail = data.contactEmail || '';
  form.province = data.province || '';
  form.city = data.city || '';
  form.address = data.address || '';
  form.latitude = data.latitude;
  form.longitude = data.longitude;
  form.introduction = data.introduction || '';
}

async function loadData() {
  if (!authStore.currentOrganizationId) {
    ElMessage.warning('请先选择机构');
    return;
  }
  loading.value = true;
  try {
    const response = await getOrganizationProfileApi();
    profile.value = response.data;
    applyForm(response.data);
    editing.value = false;
  } catch {
    profile.value = null;
  } finally {
    loading.value = false;
  }
}

function startEdit() {
  if (!canEdit.value) {
    ElMessage.warning('只有机构创建人或管理员可以编辑机构资料');
    return;
  }
  if (profile.value) applyForm(profile.value);
  editing.value = true;
}

async function submit() {
  if (!form.name.trim()) {
    ElMessage.warning('机构名称不能为空');
    return;
  }
  await ElMessageBox.confirm('确认保存机构资料修改？', '保存确认', { type: 'warning' });
  saving.value = true;
  try {
    const response = await updateOrganizationApi({ ...form, name: form.name.trim() });
    profile.value = response.data;
    applyForm(response.data);
    editing.value = false;
    ElMessage.success('机构资料已保存');
  } finally {
    saving.value = false;
  }
}

function cancelEdit() {
  if (profile.value) applyForm(profile.value);
  editing.value = false;
}

function fullAddress(data?: OrganizationProfile | null) {
  if (!data) return '-';
  return [data.province, data.city, data.address].filter(Boolean).join('') || '-';
}

watch(
  () => authStore.currentOrganizationId,
  () => {
    profile.value = null;
    void loadData();
  }
);

onMounted(loadData);
</script>

<template>
  <div v-loading="loading" class="page-surface profile-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Organization Profile</p>
        <h1>机构资料</h1>
        <p>查看和维护当前机构的基础信息，普通员工可查看，创建人和管理员可编辑。</p>
      </div>
      <div class="heading-actions">
        <el-button @click="loadData">
          <RefreshCw :size="15" />
          刷新
        </el-button>
        <el-button v-if="!editing && canEdit" type="primary" @click="startEdit">
          <Edit3 :size="15" />
          编辑资料
        </el-button>
      </div>
    </header>

    <section class="profile-layout">
      <aside class="section-panel profile-summary">
        <div class="org-mark">
          <Building2 :size="30" />
        </div>
        <h2>{{ profile?.name || '当前机构' }}</h2>
        <p>{{ profile?.type || '未填写机构类型' }}</p>
        <el-tag :type="statusType" effect="plain">{{ profile?.statusText || '-' }}</el-tag>
        <div class="summary-list">
          <div>
            <span>机构ID</span>
            <strong>{{ profile?.id || '-' }}</strong>
          </div>
          <div>
            <span>创建时间</span>
            <strong>{{ profile?.createdAt || '-' }}</strong>
          </div>
          <div>
            <span>更新时间</span>
            <strong>{{ profile?.updatedAt || '-' }}</strong>
          </div>
        </div>
      </aside>

      <main class="section-panel profile-main">
        <template v-if="!editing">
          <div class="info-section">
            <h3>基础信息</h3>
            <div class="info-grid">
              <div>
                <span>机构名称</span>
                <strong>{{ profile?.name || '-' }}</strong>
              </div>
              <div>
                <span>机构类型</span>
                <strong>{{ profile?.type || '-' }}</strong>
              </div>
              <div>
                <span>资质编号</span>
                <strong>{{ profile?.licenseCode || '-' }}</strong>
              </div>
              <div>
                <span>联系人</span>
                <strong>{{ profile?.contactName || '-' }}</strong>
              </div>
              <div>
                <span>联系电话</span>
                <strong>{{ profile?.contactPhone || '-' }}</strong>
              </div>
              <div>
                <span>联系邮箱</span>
                <strong>{{ profile?.contactEmail || '-' }}</strong>
              </div>
              <div class="wide">
                <span>机构地址</span>
                <strong>{{ fullAddress(profile) }}</strong>
              </div>
            </div>
          </div>

          <div class="info-section">
            <h3>机构简介</h3>
            <p class="profile-text">{{ profile?.introduction || '暂未填写机构简介' }}</p>
          </div>
        </template>

        <el-form v-else label-width="96px" class="profile-form">
          <el-row :gutter="14">
            <el-col :span="12">
              <el-form-item label="机构名称" required>
                <el-input v-model="form.name" maxlength="50" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="机构类型">
                <el-input v-model="form.type" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="资质编号">
                <el-input v-model="form.licenseCode" maxlength="60" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人">
                <el-input v-model="form.contactName" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系电话">
                <el-input v-model="form.contactPhone" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系邮箱">
                <el-input v-model="form.contactEmail" maxlength="80" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="省份">
                <el-input v-model="form.province" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="城市">
                <el-input v-model="form.city" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="详细地址">
                <el-input v-model="form.address" maxlength="120" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="机构简介">
                <el-input v-model="form.introduction" type="textarea" :rows="7" maxlength="600" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>

          <div class="form-actions">
            <el-button @click="cancelEdit">取消</el-button>
            <el-button type="primary" :loading="saving" @click="submit">
              <Save :size="15" />
              保存
            </el-button>
          </div>
        </el-form>
      </main>
    </section>
  </div>
</template>

<style scoped>
.profile-page {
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

.profile-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.section-panel {
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
}

.profile-summary,
.profile-main {
  min-height: 0;
  overflow: auto;
}

.profile-summary {
  padding: 22px;
}

.org-mark {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: #eff6ff;
  color: #1d4ed8;
}

.profile-summary h2,
.profile-summary p {
  margin: 0;
}

.profile-summary h2 {
  color: #0f172a;
  font-size: 20px;
}

.profile-summary p {
  margin: 6px 0 14px;
  color: #64748b;
  font-size: 13px;
}

.summary-list {
  display: grid;
  gap: 14px;
  margin-top: 20px;
}

.summary-list span,
.info-grid span {
  display: block;
  margin-bottom: 5px;
  color: #64748b;
  font-size: 12px;
}

.summary-list strong,
.info-grid strong {
  color: #1f2937;
  font-size: 14px;
  word-break: break-word;
}

.profile-main {
  padding: 20px;
}

.info-section + .info-section {
  margin-top: 22px;
}

.info-section h3 {
  margin: 0 0 14px;
  color: #0f172a;
  font-size: 16px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.info-grid .wide {
  grid-column: 1 / -1;
}

.profile-text {
  margin: 0;
  color: #334155;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.profile-form {
  max-width: 900px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 6px;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

@media (max-width: 1120px) {
  .profile-layout {
    grid-template-columns: 1fr;
    overflow: auto;
  }

  .profile-summary,
  .profile-main {
    overflow: visible;
  }
}
</style>
