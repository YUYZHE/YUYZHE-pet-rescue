<script setup lang="ts">
import { h, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox, ElTag, ElTooltip, ElButton, ElDropdown, ElDropdownMenu, ElDropdownItem, type Column, type FormInstance, type FormRules } from 'element-plus';
import { Eye, FileEdit, PawPrint, Plus, Search, Upload, EllipsisVertical, Trash2, RefreshCw } from 'lucide-vue-next';
import { createAnimalApi, deleteAnimalApi, getAnimalPageApi, getAnimalStatusCountApi, updateAnimalApi, updateAnimalStatusApi } from '@/api/animal';
import { uploadFileApi } from '@/api/file';
import type { AnimalPageQuery, AnimalSavePayload, AnimalStatusCount, OrgAnimal } from '@/types/animal';
import type { PageResult } from '@/types/api';
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from '@/constants';
import { animalStatusMap } from '@/constants/status';

const router = useRouter();
const loading = ref(false);
const list = shallowRef<OrgAnimal[]>([]);
const total = ref(0);
const query = reactive<AnimalPageQuery>({ pageNo: 1, pageSize: DEFAULT_PAGE_SIZE });

/* ===== 状态统计 ===== */
const statusCounts = ref<AnimalStatusCount[]>([]);
const statusTotal = ref(0);
const fetchStatusCounts = async () => {
  try {
    const res = await getAnimalStatusCountApi();
    statusCounts.value = res.data as unknown as AnimalStatusCount[];
    statusTotal.value = statusCounts.value.reduce((s, c) => s + c.count, 0);
  } catch { /* 静默 */ }
};
const getCountByStatus = (status: number) => statusCounts.value.find(c => c.status === status)?.count ?? 0;

const speciesOptions = [
  { label: '全部物种', value: '' },
  { label: '狗', value: '狗' },
  { label: '猫', value: '猫' },
  { label: '其他', value: '其他' }
];

const fetchList = async () => {
  loading.value = true;
  try {
    const p: Record<string, unknown> = { pageNo: query.pageNo, pageSize: query.pageSize };
    if (query.species) p.species = query.species;
    if (query.status !== undefined) p.status = query.status;
    if (query.keyword) p.keyword = query.keyword;
    const res = await getAnimalPageApi(p as unknown as AnimalPageQuery);
    const page = res.data as unknown as PageResult<OrgAnimal>;
    list.value = page.records;
    total.value = page.total;
  } finally {
    loading.value = false;
  }
};

onMounted(() => { fetchList(); fetchStatusCounts(); });

const handleSearch = () => { query.pageNo = 1; fetchList(); };
const handleFilterChange = () => { query.pageNo = 1; fetchList(); };
const handlePageChange = (p: number) => { query.pageNo = p; fetchList(); };
const handleSizeChange = (s: number) => { query.pageSize = s; query.pageNo = 1; fetchList(); };

const handleToggleStatus = async (row: OrgAnimal) => {
  const isOnline = row.status >= 1 && row.status <= 4;
  const target = isOnline ? 5 : 1;
  const text = target === 1 ? '发布' : '下架';
  try {
    await ElMessageBox.confirm(`确定要${text}「${row.name}」吗？`, '提示', { confirmButtonText: text, cancelButtonText: '取消', type: 'warning' });
    await updateAnimalStatusApi(row.id, target);
    ElMessage.success(`${text}成功`);
    fetchList(); fetchStatusCounts();
  } catch { /* 取消 */ }
};

const handleDelete = async (row: OrgAnimal) => {
  try {
    await ElMessageBox.confirm(`确定要删除「${row.name}」吗？此操作不可恢复。`, '确认删除', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' });
    await deleteAnimalApi(row.id);
    ElMessage.success('已删除');
    fetchList(); fetchStatusCounts();
  } catch { /* 取消 */ }
};

// 统一下发操作指令
const handleCommand = (cmd: string, row: OrgAnimal) => {
  if (cmd === 'detail') goDetail(row.id);
  else if (cmd === 'toggle') handleToggleStatus(row);
  else if (cmd === 'delete') handleDelete(row);
};

const genderLabel = (g: string) => g === 'M' ? '公' : g === 'F' ? '母' : '—';
const toggleLabel = (s: number) => (s >= 1 && s <= 4) ? '下架' : '发布';
const statusLabel = (s: number, fallback: string) => (animalStatusMap as Record<number, string>)[s] || fallback || '—';
const statusTagType = (s: number): 'success' | 'warning' | 'danger' | 'primary' | 'info' => {
  const map: Record<number, 'success' | 'warning' | 'danger' | 'primary' | 'info'> = {
    0: 'info', 1: 'success', 2: 'warning', 3: 'primary', 4: 'success', 5: 'danger'
  };
  return map[s] || 'info';
};
const goDetail = (id: number) => router.push(`/animals/${id}`);

/* ===== 表格列定义 ===== */
const tableColumns: Column<OrgAnimal>[] = [
  {
    key: 'cover', dataKey: 'coverUrl', title: '封面', width: 72, flexGrow: 0,
    cellRenderer: ({ rowData }) => rowData.coverUrl
      ? h('div', { style: 'width:44px;height:38px;border-radius:6px;overflow:hidden;border:1px solid #e2e8f0;background:#f8fafc;display:flex;align-items:center;justify-content:center' }, [
          h('img', { src: rowData.coverUrl, alt: rowData.name, loading: 'lazy', decoding: 'async', style: 'width:100%;height:100%;object-fit:contain' })
        ])
      : h('div', { style: 'width:44px;height:38px;border-radius:6px;background:#f1f5f9;display:flex;align-items:center;justify-content:center;color:#94a3b8;font-size:13px' }, '—')
  },
  {
    key: 'name', dataKey: 'name', title: '名称', width: 150, flexGrow: 3,
    cellRenderer: ({ rowData }) => h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
      h('strong', { style: 'color:#111827;font-size:13px;font-weight:700;cursor:pointer', onClick: () => goDetail(rowData.id) }, rowData.name),
      h('span', { style: 'color:#94a3b8;font-size:11px' }, `#${rowData.id} · ${rowData.species || ''}`)
    ])
  },
  {
    key: 'breed', dataKey: 'breed', title: '品种', width: 120, flexGrow: 2,
    cellRenderer: ({ rowData }) => h('span', { style: 'color:#6b7280;font-size:13px' }, rowData.breed || '—')
  },
  {
    key: 'gender', dataKey: 'gender', title: '性别', width: 56, flexGrow: 0,
    cellRenderer: ({ rowData }) => h('span', { style: 'color:#6b7280;font-size:13px' }, genderLabel(rowData.gender))
  },
  {
    key: 'ageText', dataKey: 'ageText', title: '年龄', width: 80, flexGrow: 0,
    cellRenderer: ({ rowData }) => h('span', { style: 'color:#6b7280;font-size:13px' }, rowData.ageText || '—')
  },
  {
    key: 'health', dataKey: 'healthStatus', title: '健康', width: 100, flexGrow: 2,
    cellRenderer: ({ rowData }) => h(ElTag, { type: 'success', size: 'small', round: true, style: 'max-width:100px;overflow:hidden' }, () => rowData.healthStatus || '待确认')
  },
  {
    key: 'vaccine', dataKey: 'vaccinationStatus', title: '疫苗', width: 100, flexGrow: 2,
    cellRenderer: ({ rowData }) => h('span', { style: 'color:#6b7280;font-size:13px' }, rowData.vaccinationStatus || '—')
  },
  {
    key: 'sterilized', dataKey: 'sterilized', title: '绝育', width: 56, flexGrow: 0, align: 'center',
    cellRenderer: ({ rowData }) => h('span', { style: `color:${rowData.sterilized === 1 ? '#16a34a' : '#cbd5e1'};font-weight:${rowData.sterilized === 1 ? '700' : '400'}` }, rowData.sterilized === 1 ? '✓' : '—')
  },
  {
    key: 'views', dataKey: 'viewCount', title: '浏览', width: 60, flexGrow: 0, align: 'center',
    cellRenderer: ({ rowData }) => h('span', { style: 'color:#6b7280;font-size:13px' }, String(rowData.viewCount ?? 0))
  },
  {
    key: 'status', dataKey: 'status', title: '状态', width: 90, flexGrow: 0,
    cellRenderer: ({ rowData }) => h(ElTag, { type: statusTagType(rowData.status), size: 'small', round: true }, () => statusLabel(rowData.status, rowData.statusText))
  },
  {
    key: 'actions', dataKey: 'id', title: '操作', width: 100, flexGrow: 0, align: 'center',
    cellRenderer: ({ rowData }) => h('div', { style: 'display:flex;align-items:center;justify-content:center;gap:8px', onClick: (e: MouseEvent) => e.stopPropagation() }, [
      h(ElTooltip, { content: '编辑', placement: 'top', hideAfter: 0 }, {
        default: () => h(ElButton, { text: true, type: 'primary', onClick: () => openEditDialog(rowData) }, { default: () => h(FileEdit, { size: 15 }) })
      }),
      h(ElDropdown, { trigger: 'click', onCommand: (cmd: string) => handleCommand(cmd, rowData) }, {
        default: () => h(ElButton, { text: true, type: 'primary' }, { default: () => h(EllipsisVertical, { size: 15 }) }),
        dropdown: () => h(ElDropdownMenu, null, {
          default: () => [
            h(ElDropdownItem, { command: 'detail' }, { default: () => h('span', { style: 'display:flex;align-items:center;gap:6px' }, [ h(Eye, { size: 14 }), '查看详情' ]) }),
            h(ElDropdownItem, { command: 'toggle' }, { default: () => h('span', { style: 'display:flex;align-items:center;gap:6px' }, [ h(RefreshCw, { size: 14 }), toggleLabel(rowData.status) ]) }),
            h(ElDropdownItem, { command: 'delete', divided: true, style: 'color: var(--el-color-danger)' }, { default: () => h('span', { style: 'display:flex;align-items:center;gap:6px' }, [ h(Trash2, { size: 14 }), '删除' ]) })
          ]
        })
      })
    ])
  }
];

/* ===== 弹窗：新增/编辑 ===== */
const dialogVisible = ref(false);
const dialogMode = ref<'create' | 'edit'>('create');
const dialogSubmitting = ref(false);
const formRef = ref<FormInstance>();
const coverFile = ref<File | null>(null);
const coverPreview = ref('');

const form = reactive<AnimalSavePayload & { _weightStr?: string }>({
  name: '', species: '', breed: '', gender: '', size: '', birthDate: '', color: '',
  weightKg: undefined, rescueDate: '', status: 0, healthStatus: '', sterilized: 0,
  vaccinationStatus: '', intakeReason: '', activityLevel: undefined, careDifficulty: undefined,
  goodWithChildren: 0, goodWithElderly: 0, needCompanyLevel: undefined
});

const formRules: FormRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  species: [{ required: true, message: '请选择物种', trigger: 'change' }],
  birthDate: [{ required: true, message: '请选择出生日期', trigger: 'change' }]
};

const openCreateDialog = () => { resetForm(); dialogMode.value = 'create'; dialogVisible.value = true; };

const openEditDialog = (row: OrgAnimal) => {
  resetForm(); dialogMode.value = 'edit';
  Object.assign(form, {
    id: row.id, name: row.name, species: row.species, breed: row.breed || '', gender: row.gender || '',
    size: row.size || '', birthDate: row.birthDate || '', color: row.color || '',
    _weightStr: row.weightKg ? String(row.weightKg) : '', weightKg: row.weightKg,
    rescueDate: row.rescueDate || '', status: row.status, healthStatus: row.healthStatus || '',
    sterilized: row.sterilized ?? 0, vaccinationStatus: row.vaccinationStatus || '',
    intakeReason: row.intakeReason || '', activityLevel: row.activityLevel, careDifficulty: row.careDifficulty,
    goodWithChildren: row.goodWithChildren ?? 0, goodWithElderly: row.goodWithElderly ?? 0, needCompanyLevel: row.needCompanyLevel
  });
  coverPreview.value = row.coverUrl || '';
  dialogVisible.value = true;
};

const resetForm = () => {
  formRef.value?.resetFields();
  Object.assign(form, {
    id: undefined, name: '', species: '', breed: '', gender: '', size: '', birthDate: '', color: '',
    _weightStr: '', weightKg: undefined, rescueDate: '', coverObjectName: undefined, status: 0,
    healthStatus: '', sterilized: 0, vaccinationStatus: '', intakeReason: '', activityLevel: undefined,
    careDifficulty: undefined, goodWithChildren: 0, goodWithElderly: 0, needCompanyLevel: undefined
  });
  coverFile.value = null; coverPreview.value = '';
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

const submitForm = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  dialogSubmitting.value = true;
  try {
    let obj = form.coverObjectName || '';
    if (coverFile.value) { const r = await uploadFileApi(coverFile.value, 'ANIMAL_IMAGE'); obj = r.data.objectName; }
    if (form._weightStr) form.weightKg = parseFloat(form._weightStr);
    const payload: AnimalSavePayload = {
      name: form.name, species: form.species, breed: form.breed || undefined, gender: form.gender || undefined,
      size: form.size || undefined, birthDate: form.birthDate || undefined, color: form.color || undefined,
      weightKg: form.weightKg, rescueDate: form.rescueDate || undefined, coverObjectName: obj || undefined,
      status: form.status, healthStatus: form.healthStatus || undefined, sterilized: form.sterilized,
      vaccinationStatus: form.vaccinationStatus || undefined, intakeReason: form.intakeReason || undefined,
      activityLevel: form.activityLevel, careDifficulty: form.careDifficulty, goodWithChildren: form.goodWithChildren,
      goodWithElderly: form.goodWithElderly, needCompanyLevel: form.needCompanyLevel
    };
    if (dialogMode.value === 'edit' && form.id) {
      await updateAnimalApi(form.id, payload); ElMessage.success('已更新');
    } else {
      await createAnimalApi(payload); ElMessage.success(form.status === 0 ? '已保存为草稿' : '已发布');
    }
    dialogVisible.value = false; fetchList(); fetchStatusCounts();
  } finally { dialogSubmitting.value = false; }
};

const activeStep = ref(0);
const nextStep = async () => {
  if (activeStep.value === 0) { const valid = await formRef.value?.validateField(['name', 'species', 'birthDate']).catch(() => false); if (!valid) return; }
  if (activeStep.value < 2) activeStep.value++;
};
const prevStep = () => { if (activeStep.value > 0) activeStep.value--; };
</script>

<template>
  <div class="page-surface">
    <!-- 状态概览卡片 -->
    <div class="status-cards">
      <div class="status-card" :class="{ active: query.status === undefined }" @click="query.status = undefined; handleFilterChange()">
        <div class="status-card__icon all"><PawPrint :size="18" /></div>
        <div class="status-card__info"><span>全部</span><strong>{{ statusTotal }}</strong></div>
      </div>
      <div v-for="s in [
        { v: 0, label: '草稿', cls: 'draft' }, { v: 1, label: '可领养', cls: 'adoptable' },
        { v: 2, label: '已预约', cls: 'reserved' }, { v: 3, label: '试养中', cls: 'trial' },
        { v: 4, label: '已领养', cls: 'adopted' }, { v: 5, label: '已下架', cls: 'offline' }
      ]" :key="s.v" class="status-card" :class="{ active: query.status === s.v }" @click="query.status = s.v; handleFilterChange()">
        <div class="status-card__icon" :class="s.cls"><PawPrint :size="18" /></div>
        <div class="status-card__info"><span>{{ s.label }}</span><strong>{{ getCountByStatus(s.v) }}</strong></div>
      </div>
    </div>

    <!-- 表格面板 -->
    <div class="table-panel">
      <div class="table-panel__head">
        <div class="table-toolbar__left">
          <el-input v-model="query.keyword" placeholder="搜索名称 / 品种" clearable class="keyword-input" @keyup.enter="handleSearch" @clear="handleSearch">
            <template #prefix><Search :size="15" /></template>
          </el-input>
          <el-select v-model="query.species" placeholder="物种" clearable class="filter-select" @change="handleFilterChange">
            <el-option v-for="o in speciesOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-button @click="handleSearch">搜索</el-button>
        </div>
        <el-button type="primary" @click="openCreateDialog"><Plus :size="16" /> 新增宠物</el-button>
      </div>
      <div class="table-body" v-loading="loading">
        <el-auto-resizer>
          <template #default="{ height, width }">
            <!-- 💡 核心修复：移除了 fixed 属性，让 flex-grow 生效实现弹性铺满 -->
            <el-table-v2
              :columns="tableColumns"
              :data="list"
              :width="width"
              :height="height"
              :row-height="60"
              :header-height="42"
              row-key="id"
            />
            <div v-if="!loading && list.length === 0" class="empty-state" :style="{ height: `${height}px` }">
              <p>暂无宠物数据</p>
              <el-button type="primary" @click="openCreateDialog">新增第一只宠物</el-button>
            </div>
          </template>
        </el-auto-resizer>
      </div>
      <div class="table-panel__foot">
        <el-pagination v-model:current-page="query.pageNo" v-model:page-size="query.pageSize" :total="total" :page-sizes="PAGE_SIZE_OPTIONS" layout="total,sizes,prev,pager,next" background @current-change="handlePageChange" @size-change="handleSizeChange" />
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'edit' ? '编辑宠物' : '新增宠物'" width="min(640px, 92vw)" :close-on-click-modal="false" destroy-on-close @closed="resetForm(); activeStep = 0">
      <el-steps :active="activeStep" finish-status="success" simple style="margin-bottom: 20px">
        <el-step title="基本信息" /><el-step title="健康信息" /><el-step title="行为特征" />
      </el-steps>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="80px">
        <div v-show="activeStep === 0">
          <el-form-item label="封面图">
            <label v-if="!coverPreview" class="cover-upload__btn">
              <Upload :size="18" /> 选择图片
              <input type="file" accept="image/*" hidden @change="handleCoverChange" />
            </label>
            <div v-else class="cover-upload__preview">
              <img :src="coverPreview" alt="" /><el-button type="danger" size="small" circle @click="removeCover">✕</el-button>
            </div>
          </el-form-item>
          <el-form-item label="名称" prop="name"><el-input v-model="form.name" placeholder="给宠物起个名字" maxlength="50" /></el-form-item>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="物种" prop="species"><el-select v-model="form.species" placeholder="选择" style="width:100%"><el-option v-for="o in speciesOptions.slice(1)" :key="o.value" :label="o.label" :value="o.value" /></el-select></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="品种"><el-input v-model="form.breed" placeholder="如金毛、橘猫" /></el-form-item></el-col>
          </el-row>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="性别"><el-select v-model="form.gender" placeholder="选择" style="width:100%" clearable><el-option label="公" value="M" /><el-option label="母" value="F" /></el-select></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="体型"><el-select v-model="form.size" placeholder="体型" style="width:100%" clearable><el-option label="小型" value="小" /><el-option label="中型" value="中" /><el-option label="大型" value="大" /></el-select></el-form-item></el-col>
          </el-row>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="出生日期" prop="birthDate"><el-date-picker v-model="form.birthDate" type="date" placeholder="选日期" style="width:100%" value-format="YYYY-MM-DD" /></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="毛色"><el-input v-model="form.color" placeholder="如黄色、白色" /></el-form-item></el-col>
          </el-row>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="体重"><el-input v-model="form._weightStr" placeholder="kg"><template #suffix>kg</template></el-input></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="救助日期"><el-date-picker v-model="form.rescueDate" type="date" placeholder="选日期" style="width:100%" value-format="YYYY-MM-DD" /></el-form-item></el-col>
          </el-row>
        </div>
        <div v-show="activeStep === 1">
          <el-form-item label="健康状态"><el-input v-model="form.healthStatus" placeholder="如：健康良好、轻微皮肤病" /></el-form-item>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="绝育"><el-select v-model="form.sterilized" style="width:100%"><el-option label="已绝育" :value="1" /><el-option label="未绝育" :value="0" /></el-select></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="疫苗状态"><el-input v-model="form.vaccinationStatus" placeholder="如：猫三联已完成" /></el-form-item></el-col>
          </el-row>
          <el-form-item label="收容原因"><el-input v-model="form.intakeReason" type="textarea" :rows="3" placeholder="简述救助/收容原因" maxlength="200" show-word-limit /></el-form-item>
        </div>
        <div v-show="activeStep === 2">
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="活跃度"><el-select v-model="form.activityLevel" placeholder="选择" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="照护难度"><el-select v-model="form.careDifficulty" placeholder="选择" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
          </el-row>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="陪伴需求"><el-select v-model="form.needCompanyLevel" placeholder="选择" style="width:100%" clearable><el-option label="低" :value="1" /><el-option label="中" :value="2" /><el-option label="高" :value="3" /></el-select></el-form-item></el-col>
          </el-row>
          <el-row :gutter="12">
            <el-col :sm="12" :xs="24"><el-form-item label="适合儿童"><el-switch v-model="form.goodWithChildren" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
            <el-col :sm="12" :xs="24"><el-form-item label="适合老人"><el-switch v-model="form.goodWithElderly" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
          </el-row>
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="activeStep > 0" @click="prevStep">上一步</el-button>
          <div class="dialog-footer__right">
            <el-button @click="dialogVisible = false">取消</el-button>
            <template v-if="activeStep < 2"><el-button type="primary" @click="nextStep">下一步</el-button></template>
            <template v-else-if="dialogMode === 'create' || form.status === 0">
              <el-button :loading="dialogSubmitting" @click="form.status = 0; submitForm()">保存草稿</el-button>
              <el-button type="primary" :loading="dialogSubmitting" @click="form.status = 1; submitForm()">{{ dialogMode === 'edit' ? '发布' : '直接发布' }}</el-button>
            </template>
            <template v-else>
              <el-button type="primary" :loading="dialogSubmitting" @click="submitForm()">保存更改</el-button>
            </template>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
/* 页面布局 */
.page-surface {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
  padding: 16px 20px;
  box-sizing: border-box;
}

/* 状态卡片 - 使用CSS变量精简颜色定义 */
.status-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
  gap: 10px;
  flex-shrink: 0;
}
.status-card {
  --bg: #f1f5f9;
  --color: #64748b;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid #e5e9f2;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: all 0.18s;
  user-select: none;
}
.status-card:hover { border-color: #c4cad6; box-shadow: 0 2px 8px rgb(15 23 42 / 5%); }
.status-card.active { border-color: #1d4ed8; background: #eff6ff; box-shadow: 0 0 0 3px rgb(29 78 216 / 10%); }
.status-card__icon { width: 34px; height: 34px; border-radius: 8px; display: grid; place-items: center; flex-shrink: 0; background: var(--bg); color: var(--color); }
.status-card__icon.all { --bg: #f0fdf4; --color: #16a34a; }
.status-card__icon.draft { --bg: #f8fafc; --color: #94a3b8; }
.status-card__icon.adoptable { --bg: #dcfce7; --color: #16a34a; }
.status-card__icon.reserved { --bg: #fef3c7; --color: #d97706; }
.status-card__icon.trial { --bg: #dbeafe; --color: #2563eb; }
.status-card__icon.adopted { --bg: #ede9fe; --color: #7c3aed; }
.status-card__icon.offline { --bg: #fee2e2; --color: #dc2626; }
.status-card__info span { display: block; color: #64748b; font-size: 12px; white-space: nowrap; }
.status-card__info strong { display: block; color: #0f172a; font-size: 18px; font-weight: 800; }

/* 表格面板 */
.table-panel { display: flex; flex-direction: column; flex: 1; min-height: 0; overflow: hidden; }
.table-panel__head { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 12px 16px; border-bottom: 1px solid #edf1f7; flex-shrink: 0; }
.table-toolbar__left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.keyword-input { width: 220px; }
.filter-select { width: 110px; }
.table-body { flex: 1; min-height: 0; position: relative; }
.empty-state { position: absolute; inset: 0; display: grid; place-content: center; gap: 12px; color: #8a94a6; }
.empty-state p { margin: 0; }
.table-panel__foot { display: flex; justify-content: flex-end; padding: 10px 16px; border-top: 1px solid #edf1f7; flex-shrink: 0; }

/* 弹窗 */
.dialog-footer { display: flex; justify-content: space-between; align-items: center; }
.dialog-footer__right { display: flex; gap: 8px; margin-left: auto; }
.cover-upload__btn { width: 100px; height: 100px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; border: 2px dashed #d7dee8; border-radius: 8px; cursor: pointer; color: #8a94a6; font-size: 12px; }
.cover-upload__btn:hover { border-color: #14213d; }
.cover-upload__preview { position: relative; width: 100px; height: 100px; }
.cover-upload__preview img { width: 100%; height: 100%; border-radius: 8px; object-fit: cover; }
.cover-upload__preview button { position: absolute; top: -8px; right: -8px; }

/* 响应式 */
@media (max-width: 768px) {
  .page-surface { padding: 12px; gap: 12px; }
  .status-cards { grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 8px; }
  .table-panel__head { flex-direction: column; align-items: stretch; }
  .keyword-input { width: 100%; }
}
</style>
