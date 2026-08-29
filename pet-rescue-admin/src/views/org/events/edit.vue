<script setup lang="ts">
import '@wangeditor/editor/dist/css/style.css';

import { computed, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Editor, Toolbar } from '@wangeditor/editor-for-vue';
import type { IDomEditor, IEditorConfig, IToolbarConfig } from '@wangeditor/editor';
import { ArrowLeft, CalendarDays, ImagePlus, Save } from 'lucide-vue-next';
import { ElMessage } from 'element-plus';
import { createOrgEventApi, getOrgEventDetailApi, updateOrgEventApi } from '@/api/event';
import { uploadFileApi } from '@/api/file';
import { useAuthStore } from '@/stores/auth';
import type { OrgEventSavePayload } from '@/types/event';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const loading = ref(false);
const saving = ref(false);
const uploadingCover = ref(false);
const editorRef = shallowRef<IDomEditor | undefined>();
const coverPreview = ref('');
const mode = 'default';

const form = reactive<OrgEventSavePayload>({
  organizationId: 0,
  title: '',
  description: '',
  contentHtml: '',
  coverImage: '',
  location: '',
  eventType: 0,
  startAt: '',
  endAt: '',
  volunteersNeeded: 0,
  donationGoal: 0,
  status: 0
});

const isEdit = computed(() => Boolean(route.params.id));
const pageTitle = computed(() => (isEdit.value ? '编辑活动' : '新建活动'));

const toolbarConfig: Partial<IToolbarConfig> = {
  excludeKeys: ['fullScreen']
};

const editorConfig: Partial<IEditorConfig> = {
  placeholder: '写清活动背景、时间安排、集合要求、参与条件和注意事项。',
  MENU_CONF: {
    uploadImage: {
      async customUpload(file: File, insertFn: (url: string, alt?: string, href?: string) => void) {
        const res = await uploadFileApi(file, 'EVENT_CONTENT_IMAGE');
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

const fetchEvent = async () => {
  const organizationId = organizationReady();
  const id = Number(route.params.id);
  if (!organizationId || !id) return;
  loading.value = true;
  try {
    const res = await getOrgEventDetailApi(id, organizationId);
    const event = res.data;
    Object.assign(form, {
      organizationId,
      title: event.title,
      description: event.description || '',
      contentHtml: event.contentHtml || '',
      coverImage: event.coverImageObjectName || event.coverImage || '',
      location: event.location || '',
      eventType: event.eventType || 0,
      startAt: normalizeDateTime(event.startAt),
      endAt: normalizeDateTime(event.endAt),
      volunteersNeeded: event.volunteersNeeded || 0,
      donationGoal: event.donationGoal || 0,
      status: event.status
    });
    coverPreview.value = event.coverImage || '';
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
    const res = await uploadFileApi(file, 'EVENT_COVER_IMAGE');
    form.coverImage = res.data.objectName;
    coverPreview.value = res.data.previewUrl;
    ElMessage.success('封面已上传');
  } finally {
    uploadingCover.value = false;
  }
};

const saveEvent = async () => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  if (!form.title.trim()) {
    ElMessage.warning('请填写活动标题');
    return;
  }
  if (!form.startAt || !form.endAt) {
    ElMessage.warning('请选择活动时间');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      ...form,
      organizationId,
      title: form.title.trim(),
      description: form.description?.trim(),
      contentHtml: form.contentHtml?.trim()
    };
    const id = Number(route.params.id);
    if (isEdit.value && id) {
      await updateOrgEventApi(id, payload);
      ElMessage.success('活动已更新');
    } else {
      await createOrgEventApi(payload);
      ElMessage.success('活动已创建');
    }
    void router.push('/events');
  } finally {
    saving.value = false;
  }
};

const goBack = () => {
  void router.push('/events');
};

const normalizeDateTime = (value: string | null | undefined) => (value ? value.replace(' ', 'T').slice(0, 19) : '');

onMounted(() => {
  const organizationId = organizationReady();
  if (!organizationId) return;
  form.organizationId = organizationId;
  if (isEdit.value) {
    void fetchEvent();
  }
});

onBeforeUnmount(() => {
  editorRef.value?.destroy();
});
</script>

<template>
  <div v-loading="loading" class="page-surface event-edit-page">
    <header class="page-heading">
      <div>
        <p class="page-heading__eyebrow">Event Editor</p>
        <h1>{{ pageTitle }}</h1>
        <p>编辑活动基础信息、封面图和富文本正文，用户端会按动态内容展示。</p>
      </div>
      <div class="page-actions">
        <el-button @click="goBack">
          <ArrowLeft :size="15" />
          返回列表
        </el-button>
        <el-button type="primary" :loading="saving" @click="saveEvent">
          <Save :size="15" />
          保存活动
        </el-button>
      </div>
    </header>

    <section class="editor-layout">
      <div class="section-panel editor-main">
        <el-form label-position="top">
          <div class="form-grid">
            <el-form-item label="活动标题" required>
              <el-input v-model="form.title" maxlength="100" placeholder="如：周末领养日 / 清洁救助站" />
            </el-form-item>
            <el-form-item label="活动类型">
              <el-select v-model="form.eventType">
                <el-option label="普通公益" :value="0" />
                <el-option label="志愿服务" :value="1" />
                <el-option label="领养宣传" :value="2" />
              </el-select>
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="开始时间" required>
              <el-date-picker v-model="form.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始时间" />
            </el-form-item>
            <el-form-item label="结束时间" required>
              <el-date-picker v-model="form.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束时间" />
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="活动地点">
              <el-input v-model="form.location" maxlength="100" placeholder="活动地点或集合地点" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="form.status">
                <el-option label="未开始" :value="0" />
                <el-option label="进行中" :value="1" />
                <el-option label="已结束" :value="2" />
                <el-option label="已取消" :value="3" />
              </el-select>
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="志愿者数">
              <el-input-number v-model="form.volunteersNeeded" :min="0" :step="1" controls-position="right" />
            </el-form-item>
            <el-form-item label="筹款目标">
              <el-input-number v-model="form.donationGoal" :min="0" :step="100" controls-position="right" />
            </el-form-item>
          </div>

          <el-form-item label="活动摘要">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="用于动态列表摘要，建议一两句话说明活动重点。"
            />
          </el-form-item>

          <el-form-item label="活动正文">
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
          <img v-if="coverPreview" :src="coverPreview" alt="活动封面" />
          <span v-else>
            <ImagePlus :size="28" />
            上传封面
          </span>
        </label>
        <p class="side-tip">封面图会展示在活动卡片和详情顶部。图片会上传到对象存储，不需要手动粘贴链接。</p>

        <h2>用户侧预览</h2>
        <article class="preview-card">
          <div class="preview-cover">
            <img v-if="coverPreview" :src="coverPreview" alt="活动封面预览" />
            <CalendarDays v-else :size="30" />
          </div>
          <div class="preview-body">
            <strong>{{ form.title || '活动标题' }}</strong>
            <span>{{ form.description || '活动摘要会显示在动态列表中。' }}</span>
          </div>
        </article>
      </aside>
    </section>
  </div>
</template>

<style scoped>
.event-edit-page {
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
  background: #eff6ff;
  color: #1d4ed8;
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
