<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowLeft,
  Building2,
  CheckCircle2,
  ChevronRight,
  FileText,
  Info,
  LoaderCircle,
  Plus,
  Upload,
  X
} from 'lucide-vue-next';
import { createOrganizationApplicationApi, getMyOrganizationApplicationPageApi } from '@/api/organization';
import { uploadFileApi } from '@/api/file';
import { useToast } from '@/composables/useToast';
import type { OrganizationApplication, OrganizationApplicationCreatePayload } from '@/types/organization';

type ApplicationType = OrganizationApplicationCreatePayload['applicationType'];

const router = useRouter();
const { showToast } = useToast();

const loading = ref(false);
const submitting = ref(false);
const uploading = ref(false);
const records = ref<OrganizationApplication[]>([]);
const showForm = ref(false);
const fileInputRef = ref<HTMLInputElement | null>(null);

const form = reactive<OrganizationApplicationCreatePayload>({
  applicationType: 'new_org',
  organizationName: '',
  organizationType: '',
  licenseCode: '',
  contactName: '',
  contactPhone: '',
  contactEmail: '',
  province: '',
  city: '',
  address: '',
  latitude: undefined,
  longitude: undefined,
  introduction: '',
  proofFiles: [],
  reason: ''
});

const latestApplication = computed(() => records.value[0]);
const hasPending = computed(() => records.value.some((item) => item.status === 0));

const applicationTypeOptions: Array<{ label: string; value: ApplicationType; desc: string }> = [
  { label: '新建机构', value: 'new_org', desc: '平台审核通过后创建机构，并将你设为创建人' },
  { label: '加入已有机构', value: 'bind_existing', desc: '平台审核通过后绑定已有机构，并将你设为管理员' }
];

async function loadApplications() {
  loading.value = true;
  try {
    const res = await getMyOrganizationApplicationPageApi({ pageNo: 1, pageSize: 5 });
    records.value = res.data?.records || [];
    showForm.value = records.value.length === 0;
  } finally {
    loading.value = false;
  }
}

function statusClass(status: number) {
  if (status === 1) return 'bg-emerald-50 text-emerald-700';
  if (status === 2) return 'bg-rose-50 text-rose-700';
  return 'bg-amber-50 text-amber-700';
}

function applicationTypeText(type: string) {
  return type === 'bind_existing' ? '加入已有机构' : '新建机构';
}

function previewUrl(objectName: string) {
  return `/api/file/preview?objectName=${encodeURIComponent(objectName)}&hours=24`;
}

function resetForm() {
  form.applicationType = 'new_org';
  form.targetOrganizationId = undefined;
  form.organizationName = '';
  form.organizationType = '';
  form.licenseCode = '';
  form.contactName = '';
  form.contactPhone = '';
  form.contactEmail = '';
  form.province = '';
  form.city = '';
  form.address = '';
  form.latitude = undefined;
  form.longitude = undefined;
  form.introduction = '';
  form.proofFiles = [];
  form.reason = '';
}

function validateForm() {
  if (!form.organizationName.trim()) return '请填写机构名称';
  if (!form.contactName?.trim()) return '请填写联系人';
  if (!form.contactPhone?.trim()) return '请填写联系电话';
  if (!form.city?.trim() && !form.address?.trim()) return '请填写城市或详细地址';
  if (form.applicationType === 'bind_existing' && !form.targetOrganizationId) return '加入已有机构时请填写目标机构ID';
  return '';
}

function optionalNumber(value: number | undefined) {
  return value === undefined || value === null || Number.isNaN(Number(value)) ? undefined : Number(value);
}

async function submitApplication() {
  const message = validateForm();
  if (message) {
    showToast({ message, type: 'warning' });
    return;
  }
  submitting.value = true;
  try {
    await createOrganizationApplicationApi({
      ...form,
      organizationName: form.organizationName.trim(),
      organizationType: form.organizationType?.trim() || undefined,
      licenseCode: form.licenseCode?.trim() || undefined,
      contactName: form.contactName?.trim(),
      contactPhone: form.contactPhone?.trim(),
      contactEmail: form.contactEmail?.trim() || undefined,
      province: form.province?.trim() || undefined,
      city: form.city?.trim() || undefined,
      address: form.address?.trim() || undefined,
      latitude: optionalNumber(form.latitude),
      longitude: optionalNumber(form.longitude),
      introduction: form.introduction?.trim() || undefined,
      reason: form.reason?.trim() || undefined
    });
    showToast({ message: '申请已提交，请等待平台审核', type: 'success' });
    resetForm();
    showForm.value = false;
    await loadApplications();
  } finally {
    submitting.value = false;
  }
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files || []);
  input.value = '';
  if (!files.length) return;
  if ((form.proofFiles?.length || 0) + files.length > 5) {
    showToast({ message: '最多上传5份资质材料', type: 'warning' });
    return;
  }

  uploading.value = true;
  try {
    for (const file of files) {
      const res = await uploadFileApi(file, 'ORG_PROOF_FILE', file.name);
      const objectName = res.data?.objectName;
      if (objectName) {
        form.proofFiles = [...(form.proofFiles || []), objectName];
      }
    }
    showToast({ message: '材料上传完成', type: 'success' });
  } finally {
    uploading.value = false;
  }
}

function removeProof(index: number) {
  form.proofFiles = (form.proofFiles || []).filter((_, idx) => idx !== index);
}

onMounted(loadApplications);
</script>

<template>
  <main class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] pb-24">
    <header class="sticky top-0 z-20 bg-white/95 backdrop-blur border-b border-stone-100">
      <div class="h-14 px-4 flex items-center gap-3">
        <button class="w-9 h-9 rounded-full bg-stone-50 grid place-items-center active:scale-95" @click="router.back()">
          <ArrowLeft class="w-5 h-5" />
        </button>
        <div>
          <h1 class="text-[17px] font-bold">机构入驻申请</h1>
          <p class="text-[11px] text-stone-400">提交后由平台审核开通机构端权限</p>
        </div>
      </div>
    </header>

    <section class="px-4 pt-5 space-y-4">
      <div class="rounded-3xl bg-[#94492c] text-white p-5 shadow-[0_16px_40px_-18px_rgba(148,73,44,0.8)]">
        <div class="flex items-start justify-between gap-4">
          <div>
            <p class="text-[12px] text-white/70 font-semibold">Rescue Organization</p>
            <h2 class="mt-2 text-[22px] font-black leading-7">申请成为救助机构负责人或管理员</h2>
            <p class="mt-3 text-[13px] leading-6 text-white/78">
              平台审核通过后，你可以登录机构端维护动物档案、处理领养申请、发布活动和管理回访。
            </p>
          </div>
          <div class="w-12 h-12 rounded-2xl bg-white/14 grid place-items-center shrink-0">
            <Building2 class="w-6 h-6" />
          </div>
        </div>
      </div>

      <section class="bg-white rounded-3xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.04)]">
        <div class="flex items-center justify-between mb-3">
          <h3 class="text-[15px] font-bold">我的申请</h3>
          <button
            class="text-[13px] font-bold text-[#94492c] disabled:text-stone-300"
            :disabled="hasPending"
            @click="showForm = !showForm"
          >
            {{ showForm ? '收起表单' : '新建申请' }}
          </button>
        </div>

        <div v-if="loading" class="py-8 grid place-items-center text-stone-400">
          <LoaderCircle class="w-6 h-6 animate-spin" />
        </div>

        <div v-else-if="records.length === 0" class="py-8 text-center">
          <div class="mx-auto w-12 h-12 rounded-2xl bg-stone-50 grid place-items-center text-stone-400">
            <FileText class="w-6 h-6" />
          </div>
          <p class="mt-3 text-[14px] font-bold">暂无入驻申请</p>
          <p class="mt-1 text-[12px] text-stone-400">填写下方表单后，平台会进行审核。</p>
        </div>

        <div v-else class="space-y-3">
          <article
            v-for="item in records"
            :key="item.id"
            class="rounded-2xl border border-stone-100 p-4"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="text-[15px] font-bold truncate">{{ item.organizationName }}</h4>
                <p class="mt-1 text-[12px] text-stone-400">
                  {{ applicationTypeText(item.applicationType) }} · {{ item.createdAt || '-' }}
                </p>
              </div>
              <span class="px-2.5 py-1 rounded-full text-[11px] font-bold shrink-0" :class="statusClass(item.status)">
                {{ item.statusText }}
              </span>
            </div>
            <p v-if="item.reviewRemark" class="mt-3 rounded-xl bg-stone-50 p-3 text-[12px] leading-5 text-stone-600">
              审核备注：{{ item.reviewRemark }}
            </p>
          </article>
        </div>

        <div v-if="hasPending" class="mt-3 flex items-start gap-2 rounded-2xl bg-amber-50 p-3 text-amber-700">
          <Info class="w-4 h-4 mt-0.5 shrink-0" />
          <p class="text-[12px] leading-5">已有待审核申请时，暂不建议重复提交。平台审核完成后可再次提交。</p>
        </div>
      </section>

      <section v-if="showForm && !hasPending" class="bg-white rounded-3xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.04)]">
        <h3 class="text-[15px] font-bold mb-4">申请信息</h3>

        <div class="grid grid-cols-2 gap-3 mb-4">
          <button
            v-for="option in applicationTypeOptions"
            :key="option.value"
            class="text-left rounded-2xl border p-3 active:scale-[0.99]"
            :class="form.applicationType === option.value ? 'border-[#94492c] bg-[#94492c]/5' : 'border-stone-100 bg-white'"
            @click="form.applicationType = option.value"
          >
            <span class="text-[14px] font-bold">{{ option.label }}</span>
            <span class="block mt-1 text-[11px] leading-4 text-stone-400">{{ option.desc }}</span>
          </button>
        </div>

        <div class="space-y-3">
          <label v-if="form.applicationType === 'bind_existing'" class="field">
            <span>目标机构ID</span>
            <input v-model.number="form.targetOrganizationId" type="number" min="1" placeholder="由平台或机构告知" />
          </label>

          <label class="field">
            <span>机构名称 <b>*</b></span>
            <input v-model="form.organizationName" placeholder="例如：青岛暖心动物救助站" />
          </label>

          <label class="field">
            <span>机构类型</span>
            <input v-model="form.organizationType" placeholder="救助站 / 收容所 / 领养中心" />
          </label>

          <label class="field">
            <span>资质编号</span>
            <input v-model="form.licenseCode" placeholder="没有可暂不填写" />
          </label>

          <div class="grid grid-cols-2 gap-3">
            <label class="field">
              <span>联系人 <b>*</b></span>
              <input v-model="form.contactName" placeholder="姓名" />
            </label>
            <label class="field">
              <span>联系电话 <b>*</b></span>
              <input v-model="form.contactPhone" placeholder="手机号" />
            </label>
          </div>

          <label class="field">
            <span>联系邮箱</span>
            <input v-model="form.contactEmail" placeholder="邮箱" />
          </label>

          <div class="grid grid-cols-2 gap-3">
            <label class="field">
              <span>省份</span>
              <input v-model="form.province" placeholder="山东省" />
            </label>
            <label class="field">
              <span>城市</span>
              <input v-model="form.city" placeholder="青岛市" />
            </label>
          </div>

          <label class="field">
            <span>详细地址</span>
            <input v-model="form.address" placeholder="机构详细地址" />
          </label>

          <div class="grid grid-cols-2 gap-3">
            <label class="field">
              <span>纬度</span>
              <input v-model.number="form.latitude" type="number" min="-90" max="90" step="0.000001" placeholder="36.067108" />
            </label>
            <label class="field">
              <span>经度</span>
              <input v-model.number="form.longitude" type="number" min="-180" max="180" step="0.000001" placeholder="120.382609" />
            </label>
          </div>

          <label class="field">
            <span>机构简介</span>
            <textarea v-model="form.introduction" rows="4" placeholder="简单介绍机构救助方向、规模和联系方式" />
          </label>

          <label class="field">
            <span>申请说明</span>
            <textarea v-model="form.reason" rows="3" placeholder="说明申请原因，便于平台审核" />
          </label>

          <div class="rounded-2xl border border-dashed border-stone-200 p-4">
            <div class="flex items-center justify-between gap-3">
              <div>
                <p class="text-[14px] font-bold">资质材料</p>
                <p class="mt-1 text-[12px] text-stone-400">支持图片、PDF、Word，最多5份。</p>
              </div>
              <button
                class="h-9 px-3 rounded-xl bg-stone-900 text-white text-[12px] font-bold inline-flex items-center gap-1.5 disabled:opacity-60"
                :disabled="uploading"
                @click="fileInputRef?.click()"
              >
                <LoaderCircle v-if="uploading" class="w-4 h-4 animate-spin" />
                <Upload v-else class="w-4 h-4" />
                上传
              </button>
            </div>
            <input ref="fileInputRef" type="file" multiple class="hidden" accept=".jpg,.jpeg,.png,.webp,.pdf,.doc,.docx" @change="handleFileChange" />

            <div v-if="form.proofFiles?.length" class="mt-3 space-y-2">
              <div
                v-for="(file, index) in form.proofFiles"
                :key="file"
                class="flex items-center justify-between gap-3 rounded-xl bg-stone-50 px-3 py-2"
              >
                <a class="min-w-0 text-[12px] text-stone-600 truncate" :href="previewUrl(file)" target="_blank">
                  {{ file }}
                </a>
                <button class="w-7 h-7 rounded-full bg-white grid place-items-center text-stone-500" @click="removeProof(index)">
                  <X class="w-4 h-4" />
                </button>
              </div>
            </div>
          </div>

          <button
            class="w-full h-12 rounded-2xl bg-[#94492c] text-white text-[15px] font-black inline-flex items-center justify-center gap-2 disabled:opacity-60"
            :disabled="submitting"
            @click="submitApplication"
          >
            <LoaderCircle v-if="submitting" class="w-5 h-5 animate-spin" />
            <CheckCircle2 v-else class="w-5 h-5" />
            提交入驻申请
          </button>
        </div>
      </section>

      <section v-if="latestApplication?.status === 1" class="bg-emerald-50 rounded-3xl p-4 text-emerald-800">
        <div class="flex items-center justify-between gap-3">
          <div>
            <h3 class="text-[15px] font-bold">申请已通过</h3>
            <p class="mt-1 text-[12px] leading-5">可以前往机构端登录，选择已开通的机构工作台。</p>
          </div>
          <ChevronRight class="w-5 h-5" />
        </div>
      </section>
    </section>
  </main>
</template>

<style scoped>
.field {
  display: block;
}

.field span {
  display: block;
  margin-bottom: 7px;
  color: #57534e;
  font-size: 12px;
  font-weight: 800;
}

.field b {
  color: #e11d48;
}

.field input,
.field textarea {
  width: 100%;
  border: 0;
  border-radius: 16px;
  background: #f5f5f4;
  color: #1c1c19;
  font-size: 14px;
  outline: none;
}

.field input {
  height: 46px;
  padding: 0 14px;
}

.field textarea {
  padding: 13px 14px;
  resize: none;
  line-height: 1.6;
}

.field input:focus,
.field textarea:focus {
  box-shadow: 0 0 0 2px rgb(148 73 44 / 18%);
  background: #fff;
}
</style>
