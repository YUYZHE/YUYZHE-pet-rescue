<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  ArrowLeft, CalendarDays, Eye, FileEdit, Heart, PawPrint,
  Plus, Trash2, ToggleLeft, Upload, Weight
} from 'lucide-vue-next';
import {
  getAnimalDetailApi, updateAnimalApi, updateAnimalStatusApi, deleteAnimalApi,
  addAnimalMediaApi, deleteAnimalMediaApi, setAnimalMediaCoverApi,
  getAnimalHealthRecordsApi, addAnimalHealthRecordApi,
  updateAnimalHealthRecordApi, deleteAnimalHealthRecordApi
} from '@/api/animal';
import { uploadFileApi } from '@/api/file';
import type { AnimalDetail, AnimalHealthRecord, AnimalSavePayload } from '@/types/animal';
import { animalStatusMap } from '@/constants/status';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const animal = ref<AnimalDetail | null>(null);
const activeTab = ref('info');

const animalId = computed(() => Number(route.params.id));

const fetchDetail = async () => {
  loading.value = true;
  try {
    const res = await getAnimalDetailApi(animalId.value);
    animal.value = res.data as unknown as AnimalDetail;
  } catch {
    ElMessage.error('加载失败');
    router.replace('/animals');
  } finally {
    loading.value = false;
  }
};

onMounted(fetchDetail);

/* ===== 工具函数 ===== */
const genderText = (g: string) => g === 'M' ? '公' : g === 'F' ? '母' : '未知';
const statusLabel = (s: number) => (animalStatusMap as Record<number, string>)[s] || '—';
const boolText = (v: number | undefined | null) => v === 1 ? '是' : '否';
const levelText = (v: number | undefined | null) => v === 1 ? '低' : v === 2 ? '中' : v === 3 ? '高' : '—';
const formatDate = (v: string | null | undefined) => v ? v.replace('T', ' ').slice(0, 10) : '—';
const statusTagType = (s: number): 'success' | 'warning' | 'danger' | 'primary' | 'info' => {
  const map: Record<number, 'success' | 'warning' | 'danger' | 'primary' | 'info'> = {
    0: 'info', 1: 'success', 2: 'warning', 3: 'primary', 4: 'success', 5: 'danger'
  };
  return map[s] || 'info';
};
const isOnline = (s: number) => s >= 1 && s <= 4;
const toggleLabel = (s: number) => isOnline(s) ? '下架' : '发布';
const coverUrl = computed(() => animal.value?.coverUrl || '');
const mediaList = computed(() => animal.value?.mediaList || []);
const isVideoMedia = (type: string | null | undefined) => (type || '').toLowerCase().includes('video');
const imageUrls = computed(() => mediaList.value.filter(m => !isVideoMedia(m.mediaType) && m.mediaUrl).map(m => m.mediaUrl));
const imageIndex = (media: { id: number }) => imageUrls.value.indexOf(mediaList.value.find(m => m.id === media.id)?.mediaUrl || '');

/* ===== 视频预览弹窗 ===== */
const videoPreviewVisible = ref(false);
const videoPreviewUrl = ref('');
const openVideoPreview = (url: string) => { videoPreviewUrl.value = url; videoPreviewVisible.value = true; };

/* ===== 状态切换 ===== */
const handleToggleStatus = async () => {
  if (!animal.value) return;
  const target = isOnline(animal.value.status) ? 5 : 1;
  const text = toggleLabel(animal.value.status);
  try {
    await ElMessageBox.confirm(`确定要${text}「${animal.value.name}」吗？`, '提示', { confirmButtonText: text, cancelButtonText: '取消', type: 'warning' });
    await updateAnimalStatusApi(animal.value.id, target);
    ElMessage.success(`${text}成功`);
    fetchDetail();
  } catch { /* 取消 */ }
};

/* ===== 删除动物 ===== */
const handleDelete = async () => {
  if (!animal.value) return;
  try {
    await ElMessageBox.confirm(`确定要删除「${animal.value.name}」吗？此操作不可恢复。`, '确认删除', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' });
    await deleteAnimalApi(animal.value.id);
    ElMessage.success('已删除');
    router.replace('/animals');
  } catch { /* 取消 */ }
};

/* ===== 媒体操作 ===== */
const mediaUploading = ref(false);
const handleMediaUpload = async (e: Event) => {
  const files = (e.target as HTMLInputElement).files;
  if (!files?.length || !animal.value) return;
  mediaUploading.value = true;
  const isVideo = (f: File) => (f.type || '').startsWith('video/');
  try {
    for (const file of Array.from(files)) {
      const uploadRes = await uploadFileApi(file, isVideo(file) ? 'ANIMAL_VIDEO' : 'ANIMAL_IMAGE');
      await addAnimalMediaApi(animal.value.id, { objectName: uploadRes.data.objectName, mediaType: isVideo(file) ? 'video' : 'image' });
    }
    ElMessage.success('上传成功');
    fetchDetail();
  } catch { ElMessage.error('上传失败'); } finally {
    mediaUploading.value = false;
    (e.target as HTMLInputElement).value = '';
  }
};

const handleDeleteMedia = async (mediaId: number) => {
  if (!animal.value) return;
  try {
    await ElMessageBox.confirm('确定删除此媒体文件？', '确认', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' });
    await deleteAnimalMediaApi(animal.value.id, mediaId);
    ElMessage.success('已删除');
    fetchDetail();
  } catch { /* 取消 */ }
};

const handleSetCover = async (mediaId: number) => {
  if (!animal.value) return;
  await setAnimalMediaCoverApi(animal.value.id, mediaId);
  ElMessage.success('已设为封面');
  fetchDetail();
};

/* ===== 健康记录 ===== */
const healthRecords = ref<AnimalHealthRecord[]>([]);
const healthDialogVisible = ref(false);
const healthDialogMode = ref<'add' | 'edit'>('add');
const healthSubmitting = ref(false);
const healthFormRef = ref();
const healthForm = reactive({ examinationDate: '', veterinarian: '', weightKg: undefined as number | undefined, _weightStr: '', healthDetails: '', vaccinesAdministered: '', surgeryDetails: '', remark: '' });
const healthFormRules = { examinationDate: [{ required: true, message: '请选择检查日期', trigger: 'change' }] };
let editingRecordId: number | null = null;

const fetchHealthRecords = async () => {
  if (!animal.value) return;
  try {
    const res = await getAnimalHealthRecordsApi(animal.value.id);
    healthRecords.value = res.data as unknown as AnimalHealthRecord[];
  } catch { /* 静默 */ }
};

const openHealthDialog = (record?: AnimalHealthRecord) => {
  healthDialogMode.value = record ? 'edit' : 'add';
  editingRecordId = record?.id ?? null;
  Object.assign(healthForm, {
    examinationDate: record?.examinationDate || '', veterinarian: record?.veterinarian || '',
    _weightStr: record?.weightKg ? String(record.weightKg) : '', weightKg: record?.weightKg,
    healthDetails: record?.healthDetails || '', vaccinesAdministered: record?.vaccinesAdministered || '',
    surgeryDetails: record?.surgeryDetails || '', remark: record?.remark || ''
  });
  healthDialogVisible.value = true;
};

const submitHealthRecord = async () => {
  const valid = await healthFormRef.value?.validate().catch(() => false);
  if (!valid || !animal.value) return;
  healthSubmitting.value = true;
  try {
    if (healthForm._weightStr) healthForm.weightKg = parseFloat(healthForm._weightStr);
    const payload = {
      examinationDate: healthForm.examinationDate, veterinarian: healthForm.veterinarian || undefined,
      weightKg: healthForm.weightKg, healthDetails: healthForm.healthDetails || undefined,
      vaccinesAdministered: healthForm.vaccinesAdministered || undefined,
      surgeryDetails: healthForm.surgeryDetails || undefined, remark: healthForm.remark || undefined
    };
    if (healthDialogMode.value === 'edit' && editingRecordId) {
      await updateAnimalHealthRecordApi(animal.value.id, editingRecordId, payload);
      ElMessage.success('已更新');
    } else {
      await addAnimalHealthRecordApi(animal.value.id, payload);
      ElMessage.success('已添加');
    }
    healthDialogVisible.value = false;
    fetchHealthRecords();
    fetchDetail(); // 刷新详情（可能同步了健康状态/疫苗）
  } finally { healthSubmitting.value = false; }
};

const handleDeleteHealthRecord = async (recordId: number) => {
  if (!animal.value) return;
  try {
    await ElMessageBox.confirm('确定删除此检查记录？', '确认', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' });
    await deleteAnimalHealthRecordApi(animal.value.id, recordId);
    ElMessage.success('已删除');
    fetchHealthRecords();
  } catch { /* 取消 */ }
};

// 进入健康档案 tab 时加载列表
const handleTabChange = (name: string | number) => {
  if (name === 'health') fetchHealthRecords();
};

/* ===== 编辑抽屉 ===== */
const drawerVisible = ref(false);
const drawerSubmitting = ref(false);
const formRef = ref();
const coverFile = ref<File | null>(null);
const coverPreview = ref('');
const form = reactive<AnimalSavePayload & { _weightStr?: string }>({
  name: '', species: '', breed: '', gender: '', size: '', birthDate: '',
  color: '', weightKg: undefined, rescueDate: '', status: 0,
  healthStatus: '', sterilized: 0, vaccinationStatus: '', intakeReason: '',
  activityLevel: undefined, careDifficulty: undefined,
  goodWithChildren: 0, goodWithElderly: 0, needCompanyLevel: undefined
});
const formRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  species: [{ required: true, message: '请选择物种', trigger: 'change' }],
  birthDate: [{ required: true, message: '请选择出生日期', trigger: 'change' }]
};

const openDrawer = () => {
  if (!animal.value) return;
  const a = animal.value;
  Object.assign(form, {
    name: a.name, species: a.species, breed: a.breed || '', gender: a.gender || '',
    size: a.size || '', birthDate: a.birthDate || '', color: a.color || '',
    _weightStr: a.weightKg ? String(a.weightKg) : '', weightKg: a.weightKg,
    rescueDate: a.rescueDate || '', status: a.status, healthStatus: a.healthStatus || '',
    sterilized: a.sterilized ?? 0, vaccinationStatus: a.vaccinationStatus || '',
    intakeReason: a.intakeReason || '', activityLevel: a.activityLevel,
    careDifficulty: a.careDifficulty, goodWithChildren: a.goodWithChildren ?? 0,
    goodWithElderly: a.goodWithElderly ?? 0, needCompanyLevel: a.needCompanyLevel
  });
  coverPreview.value = a.coverUrl || '';
  coverFile.value = null;
  drawerVisible.value = true;
};

const handleCoverChange = (e: Event) => {
  const file = (e.target as HTMLInputElement).files?.[0];
  if (!file) return;
  coverFile.value = file;
  coverPreview.value = URL.createObjectURL(file);
};

const removeCover = () => {
  coverFile.value = null;
  if (coverPreview.value?.startsWith('blob:')) URL.revokeObjectURL(coverPreview.value);
  coverPreview.value = '';
};

const submitEdit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid || !animal.value) return;
  drawerSubmitting.value = true;
  try {
    let obj = '';
    if (coverFile.value) { const r = await uploadFileApi(coverFile.value, 'ANIMAL_IMAGE'); obj = r.data.objectName; }
    if (form._weightStr) form.weightKg = parseFloat(form._weightStr);
    await updateAnimalApi(animal.value.id, {
      name: form.name, species: form.species, breed: form.breed || undefined,
      gender: form.gender || undefined, size: form.size || undefined,
      birthDate: form.birthDate || undefined, color: form.color || undefined,
      weightKg: form.weightKg, rescueDate: form.rescueDate || undefined,
      coverObjectName: obj || undefined, status: form.status,
      healthStatus: form.healthStatus || undefined, sterilized: form.sterilized,
      vaccinationStatus: form.vaccinationStatus || undefined,
      intakeReason: form.intakeReason || undefined,
      activityLevel: form.activityLevel, careDifficulty: form.careDifficulty,
      goodWithChildren: form.goodWithChildren, goodWithElderly: form.goodWithElderly,
      needCompanyLevel: form.needCompanyLevel
    });
    ElMessage.success('已更新');
    drawerVisible.value = false;
    fetchDetail();
  } finally { drawerSubmitting.value = false; }
};
</script>

<template>
  <div v-loading="loading" class="page-surface">
    <!-- 顶部操作栏 -->
    <div class="topbar">
      <div class="topbar__left">
        <el-button text @click="router.push('/animals')"><ArrowLeft :size="16" /> 返回列表</el-button>
        <el-divider direction="vertical" />
        <span class="topbar__title">宠物档案</span>
      </div>
      <div class="topbar__right" v-if="animal">
        <el-button type="primary" @click="openDrawer"><FileEdit :size="14" /> 编辑</el-button>
        <el-button @click="handleToggleStatus"><ToggleLeft :size="14" /> {{ toggleLabel(animal.status) }}</el-button>
        <el-button type="danger" plain @click="handleDelete"><Trash2 :size="14" /> 删除</el-button>
      </div>
    </div>

    <template v-if="animal">
      <!-- 概览卡 -->
      <div class="section-panel overview-card">
        <div class="overview-card__cover">
          <el-image v-if="coverUrl" :src="coverUrl" fit="cover" :preview-src-list="[coverUrl]" />
          <div v-else class="cover-empty"><PawPrint :size="28" /></div>
        </div>
        <div class="overview-card__body">
          <div>
            <div class="overview-card__name-row">
              <h1>{{ animal.name }}</h1>
              <el-tag :type="statusTagType(animal.status)" size="small" round>{{ statusLabel(animal.status) }}</el-tag>
            </div>
            <p class="overview-card__meta">#{{ animal.id }} · {{ animal.species }} · {{ animal.breed || '品种未知' }} · {{ genderText(animal.gender) }} · {{ animal.ageText || '年龄未知' }}</p>
          </div>
          <div class="overview-card__tags">
            <el-tag v-if="animal.sterilized === 1" type="success" size="small" effect="plain" round>已绝育</el-tag>
            <el-tag v-if="animal.vaccinationStatus" type="primary" size="small" effect="plain" round>{{ animal.vaccinationStatus }}</el-tag>
            <el-tag v-if="animal.healthStatus" type="success" size="small" effect="plain" round>{{ animal.healthStatus }}</el-tag>
            <el-tag v-if="animal.size" size="small" effect="plain" round>{{ animal.size }}型</el-tag>
            <el-tag v-if="animal.color" size="small" effect="plain" round>{{ animal.color }}</el-tag>
          </div>
          <div class="overview-card__stats">
            <div class="ov-stat"><Weight :size="15" /><div><span>体重</span><strong>{{ animal.weightKg ? `${animal.weightKg}kg` : '—' }}</strong></div></div>
            <div class="ov-stat"><CalendarDays :size="15" /><div><span>生日</span><strong>{{ formatDate(animal.birthDate) }}</strong></div></div>
            <div class="ov-stat"><Eye :size="15" /><div><span>浏览</span><strong>{{ animal.viewCount ?? 0 }}</strong></div></div>
            <div class="ov-stat"><Heart :size="15" /><div><span>申请</span><strong>{{ animal.activeApplicationCount ?? 0 }}</strong></div></div>
          </div>
        </div>
      </div>

      <!-- Tab 面板 -->
      <div class="section-panel tab-panel">
        <el-tabs v-model="activeTab" @tab-change="handleTabChange">
          <!-- 基本信息 -->
          <el-tab-pane label="基本信息" name="info">
            <div class="info-section">
              <h3 class="info-section__title">基础资料</h3>
              <el-descriptions :column="2" border size="default">
                <el-descriptions-item label="物种">{{ animal.species }}</el-descriptions-item>
                <el-descriptions-item label="品种">{{ animal.breed || '—' }}</el-descriptions-item>
                <el-descriptions-item label="性别">{{ genderText(animal.gender) }}</el-descriptions-item>
                <el-descriptions-item label="体型">{{ animal.size || '—' }}</el-descriptions-item>
                <el-descriptions-item label="毛色">{{ animal.color || '—' }}</el-descriptions-item>
                <el-descriptions-item label="体重">{{ animal.weightKg ? `${animal.weightKg}kg` : '—' }}</el-descriptions-item>
                <el-descriptions-item label="出生日期">{{ formatDate(animal.birthDate) }}</el-descriptions-item>
                <el-descriptions-item label="救助日期">{{ formatDate(animal.rescueDate) }}</el-descriptions-item>
              </el-descriptions>
            </div>
            <div class="info-section">
              <h3 class="info-section__title">健康信息</h3>
              <el-descriptions :column="2" border size="default">
                <el-descriptions-item label="健康状态"><el-tag v-if="animal.healthStatus" type="success" size="small">{{ animal.healthStatus }}</el-tag><span v-else>—</span></el-descriptions-item>
                <el-descriptions-item label="绝育"><el-tag :type="animal.sterilized === 1 ? 'success' : 'info'" size="small">{{ boolText(animal.sterilized) }}</el-tag></el-descriptions-item>
                <el-descriptions-item label="疫苗状态" :span="2">{{ animal.vaccinationStatus || '—' }}</el-descriptions-item>
              </el-descriptions>
            </div>
            <div class="info-section">
              <h3 class="info-section__title">行为特征</h3>
              <el-descriptions :column="2" border size="default">
                <el-descriptions-item label="活跃度">{{ levelText(animal.activityLevel) }}</el-descriptions-item>
                <el-descriptions-item label="照护难度">{{ levelText(animal.careDifficulty) }}</el-descriptions-item>
                <el-descriptions-item label="陪伴需求">{{ levelText(animal.needCompanyLevel) }}</el-descriptions-item>
                <el-descriptions-item label="适合儿童"><el-tag :type="animal.goodWithChildren === 1 ? 'success' : 'info'" size="small">{{ boolText(animal.goodWithChildren) }}</el-tag></el-descriptions-item>
                <el-descriptions-item label="适合老人"><el-tag :type="animal.goodWithElderly === 1 ? 'success' : 'info'" size="small">{{ boolText(animal.goodWithElderly) }}</el-tag></el-descriptions-item>
              </el-descriptions>
            </div>
            <div v-if="animal.intakeReason" class="info-section">
              <h3 class="info-section__title">收容原因</h3>
              <p class="info-text">{{ animal.intakeReason }}</p>
            </div>
          </el-tab-pane>

          <!-- 媒体管理 -->
          <el-tab-pane label="媒体管理" name="media">
            <div class="info-section__title" style="margin-bottom: 16px">
              图片与视频 ({{ mediaList.length }})
              <label class="el-button el-button--primary el-button--small" :class="{ 'is-loading': mediaUploading }" style="margin-left: auto">
                <Upload :size="14" /> {{ mediaUploading ? '上传中...' : '上传文件' }}
                <input type="file" accept="image/*,video/*" multiple hidden :disabled="mediaUploading" @change="handleMediaUpload" />
              </label>
            </div>
            <template v-if="mediaList.length > 0">
              <div class="media-grid">
                <div v-for="media in mediaList" :key="media.id" class="media-tile" @click="isVideoMedia(media.mediaType) && openVideoPreview(media.mediaUrl)">
                  <!-- 视频 -->
                  <div v-if="isVideoMedia(media.mediaType)" class="media-tile__video">
                    <video :src="media.mediaUrl" preload="metadata" playsinline muted />
                    <div class="media-tile__play-icon"><svg viewBox="0 0 24 24" fill="white" width="32" height="32"><path d="M8 5v14l11-7z"/></svg></div>
                  </div>
                  <!-- 图片 -->
                  <el-image v-else-if="media.mediaUrl" :src="media.mediaUrl" fit="cover" :preview-src-list="imageUrls" :initial-index="imageIndex(media)" />
                  <div v-else class="media-tile__error">加载失败</div>
                  <!-- 标记 -->
                  <span v-if="media.isCover === 1" class="media-tile__badge">封面</span>
                  <span v-if="isVideoMedia(media.mediaType)" class="media-tile__video-badge">视频</span>
                  <!-- 操作遮罩 -->
                  <div class="media-tile__actions" @click.stop>
                    <el-tooltip content="设为封面" placement="top"><el-button size="small" circle @click="handleSetCover(media.id)"><PawPrint :size="12" /></el-button></el-tooltip>
                    <el-tooltip content="删除" placement="top"><el-button size="small" circle type="danger" @click="handleDeleteMedia(media.id)"><Trash2 :size="12" /></el-button></el-tooltip>
                  </div>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无媒体文件" />
          </el-tab-pane>

          <!-- 健康档案 -->
          <el-tab-pane label="健康档案" name="health">
            <div class="info-section__title" style="margin-bottom: 16px">
              检查记录 ({{ healthRecords.length }})
              <el-button type="primary" size="small" style="margin-left: auto" @click="openHealthDialog()"><Plus :size="14" /> 新增记录</el-button>
            </div>
            <template v-if="healthRecords.length > 0">
              <el-timeline>
                <el-timeline-item v-for="record in healthRecords" :key="record.id" :timestamp="formatDate(record.examinationDate)" placement="top">
                  <div class="health-record-card">
                    <div class="health-record-card__header">
                      <div>
                        <strong v-if="record.veterinarian">兽医: {{ record.veterinarian }}</strong>
                        <el-tag v-if="record.weightKg" size="small" type="info" style="margin-left: 8px">{{ record.weightKg }}kg</el-tag>
                      </div>
                      <div class="health-record-card__actions">
                        <el-button text type="primary" size="small" @click="openHealthDialog(record)"><FileEdit :size="13" /></el-button>
                        <el-button text type="danger" size="small" @click="handleDeleteHealthRecord(record.id)"><Trash2 :size="13" /></el-button>
                      </div>
                    </div>
                    <el-descriptions :column="1" size="small" border style="margin-top: 8px">
                      <el-descriptions-item v-if="record.healthDetails" label="健康详情">{{ record.healthDetails }}</el-descriptions-item>
                      <el-descriptions-item v-if="record.vaccinesAdministered" label="已接种疫苗">{{ record.vaccinesAdministered }}</el-descriptions-item>
                      <el-descriptions-item v-if="record.surgeryDetails" label="手术信息">{{ record.surgeryDetails }}</el-descriptions-item>
                      <el-descriptions-item v-if="record.remark" label="备注">{{ record.remark }}</el-descriptions-item>
                    </el-descriptions>
                  </div>
                </el-timeline-item>
              </el-timeline>
            </template>
            <el-empty v-else description="暂无检查记录" />
          </el-tab-pane>

          <!-- 领养记录 -->
          <el-tab-pane label="领养记录" name="adoption">
            <template v-if="animal.activeApplicationCount && animal.activeApplicationCount > 0">
              <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 16px">
                <template #title>当前有 <strong>{{ animal.activeApplicationCount }}</strong> 个活跃的领养申请</template>
              </el-alert>
            </template>
            <p class="adoption-hint">详细申请列表请前往 <el-button link type="primary" @click="router.push('/adoptions')">领养申请</el-button> 页面查看。</p>
            <el-empty v-if="!animal.activeApplicationCount" description="暂无领养申请" />
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>

    <!-- 视频预览弹窗 -->
    <el-dialog v-model="videoPreviewVisible" title="视频预览" width="85vw" destroy-on-close append-to-body @closed="videoPreviewUrl = ''" class="video-preview-dialog">
      <video v-if="videoPreviewUrl" :src="videoPreviewUrl" controls autoplay style="width: 100%; max-height: 75vh; border-radius: 8px; background: #000; display: block" />
    </el-dialog>

    <!-- 健康记录弹窗 -->
    <el-dialog v-model="healthDialogVisible" :title="healthDialogMode === 'edit' ? '编辑检查记录' : '新增检查记录'" width="560px" destroy-on-close @closed="healthFormRef?.resetFields()">
      <el-form ref="healthFormRef" :model="healthForm" :rules="healthFormRules" label-width="90px">
        <el-form-item label="检查日期" prop="examinationDate"><el-date-picker v-model="healthForm.examinationDate" type="date" style="width:100%" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="兽医"><el-input v-model="healthForm.veterinarian" /></el-form-item>
        <el-form-item label="检查体重"><el-input v-model="healthForm._weightStr" placeholder="kg"><template #suffix>kg</template></el-input></el-form-item>
        <el-form-item label="健康详情"><el-input v-model="healthForm.healthDetails" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="已接种疫苗"><el-input v-model="healthForm.vaccinesAdministered" /></el-form-item>
        <el-form-item label="手术信息"><el-input v-model="healthForm.surgeryDetails" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="healthForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="healthDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="healthSubmitting" @click="submitHealthRecord">{{ healthDialogMode === 'edit' ? '保存' : '添加' }}</el-button>
      </template>
    </el-dialog>

    <!-- 编辑抽屉 -->
    <el-drawer v-model="drawerVisible" title="编辑宠物" size="min(560px, 92vw)" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="80px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-form-item label="封面图">
          <label v-if="!coverPreview" class="cover-upload__btn"><Upload :size="16" /> 选择图片<input type="file" accept="image/*" hidden @change="handleCoverChange" /></label>
          <div v-else class="cover-upload__preview"><img :src="coverPreview" alt="" /><el-button type="danger" size="small" circle @click="removeCover">✕</el-button></div>
        </el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" maxlength="50" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="物种" prop="species"><el-select v-model="form.species" style="width:100%"><el-option label="狗" value="狗" /><el-option label="猫" value="猫" /><el-option label="其他" value="其他" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="品种"><el-input v-model="form.breed" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="性别"><el-select v-model="form.gender" style="width:100%" clearable><el-option label="公" value="M" /><el-option label="母" value="F" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="体型"><el-select v-model="form.size" style="width:100%" clearable><el-option label="小型" value="小" /><el-option label="中型" value="中" /><el-option label="大型" value="大" /></el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="出生日期" prop="birthDate"><el-date-picker v-model="form.birthDate" type="date" style="width:100%" value-format="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="毛色"><el-input v-model="form.color" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="体重"><el-input v-model="form._weightStr" placeholder="kg"><template #suffix>kg</template></el-input></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="救助日期"><el-date-picker v-model="form.rescueDate" type="date" style="width:100%" value-format="YYYY-MM-DD" /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">健康信息</el-divider>
        <el-form-item label="健康状态"><el-input v-model="form.healthStatus" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="绝育"><el-select v-model="form.sterilized" style="width:100%"><el-option label="已绝育" :value="1" /><el-option label="未绝育" :value="0" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="疫苗状态"><el-input v-model="form.vaccinationStatus" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="收容原因"><el-input v-model="form.intakeReason" type="textarea" :rows="2" maxlength="200" show-word-limit /></el-form-item>
        <el-divider content-position="left">行为特征</el-divider>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="活跃度"><el-select v-model="form.activityLevel" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="照护难度"><el-select v-model="form.careDifficulty" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="陪伴需求"><el-select v-model="form.needCompanyLevel" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="适合儿童"><el-switch v-model="form.goodWithChildren" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="适合老人"><el-switch v-model="form.goodWithElderly" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="drawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="drawerSubmitting" @click="submitEdit">保存修改</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.page-surface { display: flex; flex-direction: column; gap: 16px; height: 100%; padding: 16px 20px; box-sizing: border-box; }
.topbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 10px 16px; background: #fff; border: 1px solid #e5e9f2; border-radius: 10px; flex-shrink: 0; }
.topbar__left { display: flex; align-items: center; gap: 4px; }
.topbar__title { color: #64748b; font-size: 13px; font-weight: 600; margin-left: 4px; }
.topbar__right { display: flex; gap: 8px; }
.overview-card { display: flex; gap: 24px; padding: 24px; flex-shrink: 0; }
.overview-card__cover { width: 200px; height: 200px; border-radius: 10px; overflow: hidden; flex-shrink: 0; background: #f1f5f9; border: 1px solid #e5e9f2; }
.overview-card__cover :deep(.el-image) { width: 100%; height: 100%; }
.cover-empty { width: 100%; height: 100%; display: grid; place-items: center; color: #94a3b8; }
.overview-card__body { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 12px; }
.overview-card__name-row { display: flex; align-items: center; gap: 10px; }
.overview-card__name-row h1 { margin: 0; color: #111827; font-size: 22px; font-weight: 800; line-height: 28px; }
.overview-card__meta { margin: 4px 0 0; color: #64748b; font-size: 13px; }
.overview-card__tags { display: flex; flex-wrap: wrap; gap: 6px; }
.overview-card__stats { display: flex; gap: 24px; margin-top: auto; padding-top: 8px; border-top: 1px solid #f1f5f9; }
.ov-stat { display: flex; align-items: center; gap: 8px; color: #64748b; }
.ov-stat div { display: flex; flex-direction: column; }
.ov-stat span { font-size: 11px; color: #94a3b8; line-height: 14px; }
.ov-stat strong { font-size: 14px; font-weight: 700; color: #111827; line-height: 20px; }
.tab-panel { flex: 1; min-height: 0; display: flex; flex-direction: column; overflow: hidden; }
.tab-panel :deep(.el-tabs) { display: flex; flex-direction: column; flex: 1; min-height: 0; }
.tab-panel :deep(.el-tabs__header) { padding: 0 20px; margin: 0; flex-shrink: 0; }
.tab-panel :deep(.el-tabs__content) { padding: 20px; flex: 1; min-height: 0; overflow: auto; }
.info-section { margin-bottom: 20px; }
.info-section:last-child { margin-bottom: 0; }
.info-section__title { margin: 0 0 12px; color: #111827; font-size: 14px; font-weight: 700; display: flex; align-items: baseline; gap: 12px; }
.info-text { color: #334155; font-size: 13px; line-height: 20px; margin: 0; padding: 12px 16px; background: #f8fafc; border-radius: 8px; border: 1px solid #e5e9f2; }
.media-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 12px; }
.media-tile { position: relative; aspect-ratio: 1; border-radius: 10px; overflow: hidden; border: 1px solid #e5e9f2; background: #f1f5f9; }
.media-tile :deep(.el-image) { width: 100%; height: 100%; }
.media-tile__badge { position: absolute; top: 8px; right: 8px; padding: 2px 8px; border-radius: 4px; background: #1d4ed8; color: #fff; font-size: 11px; font-weight: 700; z-index: 2; }
.media-tile__video-badge { position: absolute; bottom: 8px; left: 8px; padding: 2px 8px; border-radius: 4px; background: rgb(0 0 0 / 60%); color: #fff; font-size: 11px; font-weight: 600; z-index: 2; }
.media-tile__video { position: relative; width: 100%; height: 100%; background: #000; cursor: pointer; }
.media-tile__video video { width: 100%; height: 100%; object-fit: cover; }
.media-tile__play-icon { position: absolute; inset: 0; display: grid; place-items: center; pointer-events: none; background: rgb(0 0 0 / 20%); opacity: 0; transition: opacity 0.2s; }
.media-tile:hover .media-tile__play-icon { opacity: 1; }
.media-tile__actions { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; gap: 8px; background: rgb(0 0 0 / 40%); opacity: 0; transition: opacity 0.2s; z-index: 3; }
.media-tile:hover .media-tile__actions { opacity: 1; }
.media-tile__error { width: 100%; height: 100%; display: grid; place-items: center; color: #94a3b8; font-size: 12px; }
.health-record-card { background: #fff; border: 1px solid #e5e9f2; border-radius: 8px; padding: 12px; }
.health-record-card__header { display: flex; align-items: center; justify-content: space-between; }
.health-record-card__header strong { font-size: 13px; color: #111827; }
.health-record-card__actions { display: flex; gap: 4px; }
.adoption-hint { color: #64748b; font-size: 13px; margin: 0; }
.cover-upload__btn { width: 90px; height: 90px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; border: 2px dashed #d7dee8; border-radius: 8px; cursor: pointer; color: #8a94a6; font-size: 12px; }
.cover-upload__btn:hover { border-color: #14213d; }
.cover-upload__preview { position: relative; width: 90px; height: 90px; }
.cover-upload__preview img { width: 100%; height: 100%; border-radius: 8px; object-fit: cover; }
.cover-upload__preview button { position: absolute; top: -8px; right: -8px; }
.video-preview-dialog :deep(.el-dialog__body) { padding: 0; display: flex; align-items: center; justify-content: center; }
@media (max-width: 768px) {
  .page-surface { padding: 12px; gap: 12px; }
  .topbar { flex-direction: column; align-items: stretch; }
  .topbar__right { justify-content: flex-end; }
  .overview-card { flex-direction: column; }
  .overview-card__cover { width: 100%; height: 220px; }
  .overview-card__stats { flex-wrap: wrap; gap: 16px; }
}
</style>
