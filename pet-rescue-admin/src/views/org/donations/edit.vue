<script setup lang="ts">
import '@wangeditor/editor/dist/css/style.css';

import { computed, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Editor, Toolbar } from '@wangeditor/editor-for-vue';
import type { IDomEditor, IEditorConfig, IToolbarConfig } from '@wangeditor/editor';
import { ArrowLeft, CircleDollarSign, ImagePlus, Save } from 'lucide-vue-next';
import { ElMessage } from 'element-plus';
import { createOrgDonationCampaignApi, getOrgDonationCampaignDetailApi, updateOrgDonationCampaignApi } from '@/api/donation';
import { uploadFileApi } from '@/api/file';
import { useAuthStore } from '@/stores/auth';
import type { OrgDonationCampaignSavePayload } from '@/types/donation';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const loading = ref(false);
const saving = ref(false);
const uploadingCover = ref(false);
const coverPreview = ref('');
const editorRef = shallowRef<IDomEditor | undefined>();
const mode = 'default';

const form = reactive<OrgDonationCampaignSavePayload>({
  organizationId: 0,
  title: '',
  description: '',
  contentHtml: '',
  coverImage: '',
  campaignType: 0,
  targetAmount: 0,
  startAt: '',
  endAt: '',
  status: 0
});

const isEdit = computed(() => Boolean(route.params.id));
const pageTitle = computed(() => (isEdit.value ? '编辑捐赠项目' : '新建捐赠项目'));

const toolbarConfig: Partial<IToolbarConfig> = {
  excludeKeys: ['fullScreen']
};

const editorConfig: Partial<IEditorConfig> = {
  placeholder: '说明救助背景、资金用途、预算明细和后续公示方式。',
  MENU_CONF: {
    uploadImage: {
      async customUpload(file: File, insertFn: (url: string, alt?: string, href?: string) => void) {
        const res = await uploadFileApi(file, 'DONATION_CONTENT_IMAGE');
        const objectName = res.data.objectName;
        const url = `${import.meta.env.VITE_API_BASE_URL || '/api'}/file/preview?objectName=${encodeURIComponent(objectName)}`;
        insertFn(url, file.name, url);
      }
    }
  }
};

const organizationReady = () => {
  const organizationId = authStore.currentOrganizationId;
  if (!organizationId) {
    ElMessage.warning('请先选择机构');
    return null;
  }
  return organizationId;
};

const fetchCampaign = async () => {
  const organizationId = organizationReady();
  const id = Number(route.params.id);
  if (!organizationId || !id) return;
  loading.value = true;
  try {
    const res = await getOrgDonationCampaignDetailApi(id, organizationId);
    const campaign = res.data;
    Object.assign(form, {
      organizationId,
      title: campaign.title,
      description: campaign.description || '',
      contentHtml: campaign.contentHtml || '',
      coverImage: campaign.coverImageObjectName || campaign.coverImage || '',
      campaignType: campaign.campaignType || 0,
      targetAmount: Number(campaign.targetAmount || 0),
      startAt: normalizeDateTime(campaign.startAt),
      endAt: normalizeDateTime(campaign.endAt),
      status: campaign.status
    });
    coverPreview.value = campaign.coverImage || '';
  } finally {
    loading.value = false;
  }
};

const handleCreated = (editor: IDomEditor) => {
  editorRef.value = editor;
};

const handleCoverPicked = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件');
    return;
  }
  uploadingCover.value = true;
  try {
    const res = await uploadFileApi(file, 'DONATION_COVER_IMAGE');
    form.coverImage = res.data.objectName;
    coverPreview.value = res.data.previewUrl;
    ElMessage.success('封面已上传');
  } finally {
    uploadingCover.value = false;
  }
};

const saveCampaign = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  if (!form.title.trim()) {
    ElMessage.warning('请填写项目标题');
    return;
  }
  if (Number(form.targetAmount || 0) <= 0) {
    ElMessage.warning('请填写有效的目标金额');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      ...form,
      organizationId,
      title: form.title.trim(),
      description: form.description?.trim(),
      contentHtml: form.contentHtml?.trim(),
      targetAmount: Number(form.targetAmount || 0)
    };
    const id = Number(route.params.id);
    if (isEdit.value && id) {
      await updateOrgDonationCampaignApi(id, payload);
      ElMessage.success('捐赠项目已更新');
    } else {
      await createOrgDonationCampaignApi(payload);
      ElMessage.success('捐赠项目已创建');
    }
    void router.push('/donations');
  } finally {
    saving.value = false;
  }
};

const goBack = () => {
  void router.push('/donations');
};

const normalizeDateTime = (value: string | null | undefined) => (value ? value.replace(' ', 'T').slice(0, 19) : '');

onMounted(() => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  form.organizationId = organizationId;
  if (isEdit.value) {
    void fetchCampaign();
  }
});

onBeforeUnmount(() => {
  editorRef.value?.destroy();
});
</script>

<template>
  <div v-loading="loading" class="page-surface donation-edit-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Donation Editor</p>
        <h1>{{ pageTitle }}</h1>
        <p>编辑捐赠项目基础信息、封面和图文正文，用户端会在动态中的捐助栏目展示。</p>
      </div>
      <div class="page-actions">
        <el-button @click="goBack">
          <ArrowLeft :size="15" />
          返回列表
        </el-button>
        <el-button type="primary" :loading="saving" @click="saveCampaign">
          <Save :size="15" />
          保存项目
        </el-button>
      </div>
    </header>

    <section class="editor-layout">
      <div class="section-panel editor-main">
        <el-form label-position="top">
          <div class="form-grid">
            <el-form-item label="项目标题" required>
              <el-input v-model="form.title" maxlength="100" placeholder="如：猫瘟幼猫医疗救助" />
            </el-form-item>
            <el-form-item label="项目类型">
              <el-select v-model="form.campaignType">
                <el-option label="日常救助" :value="0" />
                <el-option label="医疗救助" :value="1" />
                <el-option label="物资筹备" :value="2" />
              </el-select>
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="目标金额" required>
              <el-input-number v-model="form.targetAmount" :min="1" :step="100" controls-position="right" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="form.status">
                <el-option label="募集中" :value="0" />
                <el-option label="已完成" :value="1" />
                <el-option label="已关闭" :value="2" />
              </el-select>
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="开始时间">
              <el-date-picker v-model="form.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始时间" />
            </el-form-item>
            <el-form-item label="结束时间">
              <el-date-picker v-model="form.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束时间" />
            </el-form-item>
          </div>

          <el-form-item label="项目摘要">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="用于用户端列表摘要，说明救助对象和资金用途。"
            />
          </el-form-item>

          <el-form-item label="项目正文">
            <div class="rich-editor">
              <Toolbar :editor="editorRef" :default-config="toolbarConfig" :mode="mode" />
              <Editor v-model="form.contentHtml" :default-config="editorConfig" :mode="mode" @on-created="handleCreated" />
            </div>
          </el-form-item>
        </el-form>
      </div>

      <aside class="section-panel editor-side">
        <h2>封面图</h2>
        <label class="cover-uploader" :class="{ uploading: uploadingCover }">
          <input type="file" accept="image/*" @change="handleCoverPicked" />
          <img v-if="coverPreview" :src="coverPreview" alt="捐赠项目封面" />
          <span v-else>
            <ImagePlus :size="28" />
            上传封面
          </span>
        </label>
        <p class="side-tip">封面会展示在用户端动态卡片和捐赠详情顶部，图片上传后自动生成预览地址。</p>

        <h2>用户侧预览</h2>
        <article class="preview-card">
          <div class="preview-cover">
            <img v-if="coverPreview" :src="coverPreview" alt="捐赠项目封面预览" />
            <CircleDollarSign v-else :size="30" />
          </div>
          <div class="preview-body">
            <strong>{{ form.title || '捐赠项目标题' }}</strong>
            <span>{{ form.description || '项目摘要会显示在动态列表中。' }}</span>
          </div>
        </article>
      </aside>
    </section>
  </div>
</template>

<style scoped>
.donation-edit-page {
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

.page-actions {
  display: inline-flex;
  gap: 10px;
}

.editor-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 16px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.editor-main,
.editor-side {
  min-height: 0;
  overflow-y: auto;
  padding: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.rich-editor {
  width: 100%;
  overflow: hidden;
  border: 1px solid #dfe5ef;
  border-radius: 8px;
}

.rich-editor :deep(.w-e-toolbar) {
  border-bottom: 1px solid #e5e9f2;
}

.rich-editor :deep(.w-e-text-container) {
  min-height: 380px;
}

.editor-side h2 {
  margin: 0 0 10px;
  color: #0f172a;
  font-size: 15px;
}

.cover-uploader {
  position: relative;
  display: grid;
  width: 100%;
  aspect-ratio: 16 / 10;
  place-items: center;
  overflow: hidden;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  background: #f8fafc;
  color: #64748b;
  cursor: pointer;
}

.cover-uploader.uploading {
  opacity: 0.6;
  pointer-events: none;
}

.cover-uploader input {
  display: none;
}

.cover-uploader img,
.preview-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-uploader span {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 800;
}

.side-tip {
  margin: 10px 0 22px;
  color: #64748b;
  font-size: 12px;
  line-height: 20px;
}

.preview-card {
  overflow: hidden;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
}

.preview-cover {
  height: 130px;
  display: grid;
  place-items: center;
  background: #eef6f2;
  color: #15803d;
}

.preview-body {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 12px;
}

.preview-body strong {
  color: #0f172a;
  font-size: 14px;
}

.preview-body span {
  color: #64748b;
  font-size: 12px;
  line-height: 20px;
}

:deep(.el-button .lucide) {
  margin-right: 4px;
}

@media (max-width: 1180px) {
  .editor-layout {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .editor-main,
  .editor-side {
    overflow: visible;
  }
}
</style>
