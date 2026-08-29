<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, CalendarDays, Camera, CheckCircle2, Clock, Eye, FileText, MapPin, MessageCircle, PawPrint, PenLine, PlayCircle, RotateCcw, Send, Star, X } from 'lucide-vue-next';
import { cancelMyAdoptionApi, createMyAdoptionCheckinApi, getMyAdoptionDetailApi, signMyAdoptionAgreementApi } from '@/api/my';
import { createAnimalConsultationApi } from '@/api/chat';
import { uploadFileApi } from '@/api/file';
import { useMediaPreview, type PreviewMediaItem } from '@/composables/useMediaPreview';
import { useToast } from '@/composables/useToast';
import type { AdoptionCheckinItem, AdoptionDetail } from '@/types/my';

const route = useRoute();
const router = useRouter();
const { showToast } = useToast();
const { openMediaPreview } = useMediaPreview();

const loading = ref(false);
const cancelling = ref(false);
const signing = ref(false);
const submittingCheckin = ref(false);
const uploadingMedia = ref(false);
const showCancelConfirm = ref(false);
const detail = ref<AdoptionDetail | null>(null);
const signature = ref('');

type CheckinMediaDraft = {
  type: 'image' | 'video';
  objectName: string;
  previewUrl: string;
  name: string;
};

const selectedMedia = ref<CheckinMediaDraft[]>([]);
const checkinForm = ref({
  contentText: '',
  rating: 5
});

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&q=80&w=480&h=480';

const statusSteps = [
  { status: 0, name: '提交申请' },
  { status: 1, name: '预约沟通' },
  { status: 2, name: '面谈审核' },
  { status: 3, name: '试养观察' },
  { status: 4, name: '最终确认' },
  { status: 5, name: '领养完成' }
];

const currentStepIndex = computed(() => {
  const status = detail.value?.currentStatus ?? 0;
  if (status === 6 || status === 7) return -1;
  return statusSteps.findIndex((item) => item.status === status);
});

const canCancel = computed(() => detail.value?.currentStatus === 0 || detail.value?.currentStatus === 1);
const canSignAgreement = computed(() => detail.value?.currentStatus === 4 && detail.value.agreement?.signStatus !== 1);
const canSubmitCheckin = computed(() => detail.value?.currentStatus === 3 || detail.value?.currentStatus === 5);
const stageHint = computed(() => {
  switch (detail.value?.currentStatus) {
    case 0:
      return '申请已提交，等待救助机构审核。你现在可以补充沟通，也可以取消申请。';
    case 1:
      return '机构已预约沟通，请留意线下面谈或电话安排。';
    case 2:
      return '申请正在面谈审核中，机构会结合居住环境、照护经验等继续判断。';
    case 3:
      return '当前进入试养阶段，可以通过打卡记录宠物状态，方便后续确认。';
    case 4:
      return '试养已完成，等待最终确认。若协议已生成，你可以在这里完成签署。';
    case 5:
      return '领养已通过，后续仍可提交回访记录，沉淀真实照护情况。';
    case 6:
      return '本次申请已被拒绝，可以查看时间线了解处理记录。';
    case 7:
      return '本次申请已取消，流程已结束。';
    default:
      return '申请状态正在同步，请稍后刷新查看。';
  }
});

const formatDate = (value: string | null | undefined) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api').replace(/\/$/, '');

const agreementPreviewUrl = (fileUrl: string | null | undefined) => {
  if (!fileUrl) return '';
  const value = fileUrl.trim();
  if (!value) return '';
  if (/^https?:\/\//i.test(value)) return value;
  return `${apiBaseUrl}/file/preview?objectName=${encodeURIComponent(value)}&hours=24`;
};

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!Number.isFinite(id)) {
    router.replace({ name: 'myAdoption' });
    return;
  }
  try {
    loading.value = true;
    const res = await getMyAdoptionDetailApi(id);
    if (res.code === 0 && res.data) {
      detail.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

const goBack = () => {
  router.back();
};

const goAnimalDetail = () => {
  if (!detail.value) return;
  router.push(`/animals/${detail.value.animalId}`);
};

const consulting = ref(false);
const handleConsult = async () => {
  if (!detail.value || consulting.value) return;
  try {
    consulting.value = true;
    const res = await createAnimalConsultationApi(detail.value.animalId);
    if (res.code === 0 && res.data?.sessionId) {
      router.push(`/message/${res.data.sessionId}`);
    }
  } finally {
    consulting.value = false;
  }
};

const requestCancelApplication = () => {
  if (!detail.value || cancelling.value) return;
  showCancelConfirm.value = true;
};

const closeCancelConfirm = () => {
  if (cancelling.value) return;
  showCancelConfirm.value = false;
};

const cancelApplication = async () => {
  if (!detail.value || cancelling.value) return;
  try {
    cancelling.value = true;
    const res = await cancelMyAdoptionApi(detail.value.applicationId);
    if (res.code === 0 && res.data) {
      detail.value = res.data;
      showCancelConfirm.value = false;
      showToast({ message: '申请已取消', type: 'success' });
    }
  } finally {
    cancelling.value = false;
  }
};

const signAgreement = async () => {
  if (!detail.value || signing.value) return;
  const name = signature.value.trim();
  if (!name) {
    showToast({ message: '请填写签名', type: 'error' });
    return;
  }
  try {
    signing.value = true;
    const res = await signMyAdoptionAgreementApi(detail.value.applicationId, { signature: name });
    if (res.code === 0 && res.data) {
      detail.value = res.data;
      signature.value = '';
      showToast({ message: '协议已签署', type: 'success' });
    }
  } finally {
    signing.value = false;
  }
};

const uploadCheckinMedia = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files || []);
  input.value = '';
  if (files.length === 0) return;

  const supportedFiles = files.filter((file) => file.type.startsWith('image/') || file.type.startsWith('video/'));
  if (supportedFiles.length !== files.length) {
    showToast({ message: '仅支持图片或视频文件', type: 'error' });
    return;
  }
  if (selectedMedia.value.length + supportedFiles.length > 9) {
    showToast({ message: '一次打卡最多上传9个媒体文件', type: 'error' });
    return;
  }

  try {
    uploadingMedia.value = true;
    const uploaded: CheckinMediaDraft[] = [];
    // 后端目前是单文件上传接口；这里按用户选择顺序逐个上传，失败时保留已成功的文件。
    for (const file of supportedFiles) {
      const type: CheckinMediaDraft['type'] = file.type.startsWith('video/') ? 'video' : 'image';
      const module = type === 'video' ? 'ADOPTION_CHECKIN_VIDEO' : 'ADOPTION_CHECKIN_IMAGE';
      const res = await uploadFileApi(file, module);
      if (res.code === 0 && res.data) {
        uploaded.push({
          type,
          objectName: res.data.objectName,
          previewUrl: res.data.previewUrl,
          name: file.name
        });
      }
    }
    selectedMedia.value = [...selectedMedia.value, ...uploaded];
    showToast({ message: `已上传 ${uploaded.length} 个文件`, type: 'success' });
  } finally {
    uploadingMedia.value = false;
  }
};

const removeCheckinMedia = (index: number) => {
  selectedMedia.value.splice(index, 1);
};

const submitCheckin = async () => {
  if (!detail.value || submittingCheckin.value) return;
  const contentText = checkinForm.value.contentText.trim();
  const photoUrls = selectedMedia.value.filter((media) => media.type === 'image').map((media) => media.objectName);
  const videoUrls = selectedMedia.value.filter((media) => media.type === 'video').map((media) => media.objectName);
  if (!contentText && photoUrls.length === 0 && videoUrls.length === 0) {
    showToast({ message: '请填写打卡内容或上传图片/视频', type: 'error' });
    return;
  }
  try {
    submittingCheckin.value = true;
    const res = await createMyAdoptionCheckinApi(detail.value.applicationId, {
      contentText: contentText || undefined,
      photoUrls: photoUrls.length > 0 ? photoUrls : undefined,
      videoUrls: videoUrls.length > 0 ? videoUrls : undefined,
      rating: checkinForm.value.rating
    });
    if (res.code === 0 && res.data) {
      detail.value = res.data;
      checkinForm.value = { contentText: '', rating: 5 };
      selectedMedia.value = [];
      showToast({ message: '打卡已提交', type: 'success' });
    }
  } finally {
    submittingCheckin.value = false;
  }
};

const checkinPhotos = (checkin: { photoUrl: string | null; photoUrls?: string[] | null }) => {
  return checkin.photoUrls?.length ? checkin.photoUrls : checkin.photoUrl ? [checkin.photoUrl] : [];
};

const checkinVideos = (checkin: { videoUrl: string | null; videoUrls?: string[] | null }) => {
  return checkin.videoUrls?.length ? checkin.videoUrls : checkin.videoUrl ? [checkin.videoUrl] : [];
};

const openAnimalCoverPreview = () => {
  if (!detail.value?.animalCoverUrl) return;
  openMediaPreview([
    {
      type: 'image',
      url: detail.value.animalCoverUrl,
      title: detail.value.animalName || '领养动物'
    }
  ]);
};

const draftPreviewItems = computed<PreviewMediaItem[]>(() => {
  return selectedMedia.value.map((media) => ({
    type: media.type,
    url: media.previewUrl,
    title: media.name
  }));
});

const openDraftMediaPreview = (index: number) => {
  openMediaPreview(draftPreviewItems.value, index);
};

const checkinPreviewItems = (checkin: AdoptionCheckinItem): PreviewMediaItem[] => {
  return [
    ...checkinPhotos(checkin).map((url) => ({
      type: 'image' as const,
      url,
      title: '回访照片'
    })),
    ...checkinVideos(checkin).map((url) => ({
      type: 'video' as const,
      url,
      title: '回访视频'
    }))
  ];
};

const openCheckinMediaPreview = (checkin: AdoptionCheckinItem, index: number) => {
  openMediaPreview(checkinPreviewItems(checkin), index);
};

onMounted(loadDetail);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-8 max-w-md mx-auto">
    <header class="sticky top-0 z-40 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4">
        <button type="button" class="w-10 h-10 flex items-center justify-start active:opacity-50" @click="goBack">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="flex-1 text-[17px] font-bold text-center pl-2">申请详情</h1>
        <div class="w-10"></div>
      </div>
    </header>

    <main v-if="loading" class="py-24 text-center text-sm text-stone-400">
      正在读取申请进度...
    </main>

    <main v-else-if="detail" class="px-4 py-5 space-y-4">
      <section class="bg-white rounded-2xl p-4">
        <div class="flex gap-4">
          <button
            type="button"
            class="w-24 h-24 rounded-2xl bg-stone-100 shrink-0 overflow-hidden active:scale-95"
            aria-label="预览领养动物照片"
            @click="openAnimalCoverPreview"
          >
            <img :src="detail.animalCoverUrl || fallbackCover" :alt="detail.animalName || '领养动物'" class="w-full h-full object-cover" />
          </button>
          <div class="flex-1 min-w-0">
            <div class="flex items-start justify-between gap-3">
              <h2 class="text-[19px] font-extrabold truncate">{{ detail.animalName || '动物信息待补充' }}</h2>
              <span class="shrink-0 px-2 py-1 rounded-lg text-xs font-bold bg-[#94492c]/10 text-[#94492c]">
                {{ detail.currentStatusText }}
              </span>
            </div>
            <p class="mt-2 text-xs text-stone-500 flex items-center gap-1 min-w-0">
              <MapPin class="w-3.5 h-3.5 shrink-0" />
              <span class="truncate">{{ detail.organizationName || '救助机构' }}</span>
            </p>
            <p class="mt-3 text-xs text-stone-400 flex items-center gap-1">
              <Clock class="w-3.5 h-3.5" />
              申请时间：{{ formatDate(detail.applyAt) }}
            </p>
          </div>
        </div>
        <div class="mt-3 flex gap-2">
          <button
            type="button"
            class="flex-1 h-10 rounded-xl bg-[#94492c]/10 text-[#94492c] text-xs font-bold flex items-center justify-center gap-1.5 active:scale-[0.98]"
            @click="goAnimalDetail"
          >
            <Eye class="w-3.5 h-3.5" />
            查看动物
          </button>
          <button
            type="button"
            class="flex-1 h-10 rounded-xl bg-[#56642b]/10 text-[#56642b] text-xs font-bold flex items-center justify-center gap-1.5 active:scale-[0.98] disabled:opacity-60"
            :disabled="consulting"
            @click="handleConsult"
          >
            <MessageCircle class="w-3.5 h-3.5" />
            {{ consulting ? '连接中...' : '联系机构' }}
          </button>
        </div>
        <button
          v-if="canCancel"
          type="button"
          class="mt-4 w-full h-11 rounded-2xl border border-red-100 bg-red-50 text-red-500 text-sm font-bold flex items-center justify-center gap-2 disabled:opacity-60"
          :disabled="cancelling"
          @click="requestCancelApplication"
        >
          <RotateCcw class="w-4 h-4" />
          {{ cancelling ? '正在取消...' : '取消申请' }}
        </button>
      </section>

      <section class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-4 flex items-center gap-2">
          <PawPrint class="w-4 h-4 text-[#94492c]" /> 流程进度
        </h2>
        <div class="grid grid-cols-3 gap-2">
          <div
            v-for="(step, index) in statusSteps"
            :key="step.status"
            class="rounded-xl p-3 border text-center"
            :class="index <= currentStepIndex ? 'border-[#94492c]/20 bg-[#94492c]/5 text-[#94492c]' : 'border-stone-100 bg-stone-50 text-stone-400'"
          >
            <CheckCircle2 class="w-4 h-4 mx-auto mb-1" />
            <span class="text-[11px] font-bold">{{ step.name }}</span>
          </div>
        </div>
        <p v-if="detail.currentStatus === 6 || detail.currentStatus === 7" class="mt-3 text-xs text-stone-500">
          当前申请已结束，具体原因请查看下方历史记录或联系救助机构。
        </p>
        <p class="mt-3 rounded-xl bg-stone-50 px-3 py-2 text-xs leading-5 text-stone-500">
          {{ stageHint }}
        </p>
      </section>

      <section class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
          <FileText class="w-4 h-4 text-[#56642b]" /> 申请说明
        </h2>
        <p class="text-sm leading-7 text-stone-600">
          {{ detail.applyNote || '你提交申请时未填写额外说明，机构会根据后续沟通继续审核。' }}
        </p>
      </section>

      <section v-if="detail.trial" class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
          <CalendarDays class="w-4 h-4 text-[#94492c]" /> 试养安排
        </h2>
        <div class="grid grid-cols-2 gap-3 text-sm">
          <div class="rounded-xl bg-stone-50 p-3">
            <p class="text-[11px] text-stone-400 mb-1">开始时间</p>
            <strong>{{ formatDate(detail.trial.startAt) }}</strong>
          </div>
          <div class="rounded-xl bg-stone-50 p-3">
            <p class="text-[11px] text-stone-400 mb-1">结束时间</p>
            <strong>{{ formatDate(detail.trial.endAt) }}</strong>
          </div>
        </div>
        <div class="mt-3 rounded-xl bg-[#94492c]/5 p-3 text-sm text-stone-600">
          <span class="font-bold text-[#94492c]">{{ detail.trial.statusText || '试养状态待确认' }}</span>
          <p class="mt-2 leading-6">{{ detail.trial.evaluation || '机构暂未填写试养评价。' }}</p>
        </div>
      </section>

      <section v-if="detail.agreement" class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
          <FileText class="w-4 h-4 text-[#56642b]" /> 协议信息
        </h2>
        <div class="space-y-3 text-sm">
          <div class="flex justify-between gap-4">
            <span class="text-stone-400">协议类型</span>
            <strong>{{ detail.agreement.agreementTypeText || '领养协议' }}</strong>
          </div>
          <div class="flex justify-between gap-4">
            <span class="text-stone-400">签署状态</span>
            <strong>{{ detail.agreement.signStatusText || '待签署' }}</strong>
          </div>
          <div class="flex justify-between gap-4">
            <span class="text-stone-400">签署时间</span>
            <strong>{{ formatDate(detail.agreement.signedAt) }}</strong>
          </div>
          <a
            v-if="detail.agreement.fileUrl"
            :href="agreementPreviewUrl(detail.agreement.fileUrl)"
            target="_blank"
            rel="noreferrer"
            class="block text-center h-10 leading-10 rounded-xl bg-[#56642b]/10 text-[#56642b] font-bold"
          >
            查看协议文件
          </a>
          <p v-else class="rounded-xl bg-stone-50 px-3 py-2 text-center text-xs font-bold text-stone-400">
            协议文件暂未上传
          </p>
          <div v-if="canSignAgreement" class="pt-1 space-y-2">
            <label class="block text-xs font-bold text-stone-500" for="agreement-signature">领养人签名</label>
            <input
              id="agreement-signature"
              v-model="signature"
              type="text"
              maxlength="255"
              placeholder="请输入你的姓名或确认签名"
              class="w-full h-11 rounded-xl bg-stone-50 px-3 text-sm outline-none focus:ring-2 focus:ring-[#56642b]/20"
            />
            <button
              type="button"
              class="w-full h-11 rounded-xl bg-[#56642b] text-white text-sm font-bold flex items-center justify-center gap-2 disabled:opacity-60"
              :disabled="signing"
              @click="signAgreement"
            >
              <PenLine class="w-4 h-4" />
              {{ signing ? '正在签署...' : '签署协议' }}
            </button>
          </div>
        </div>
      </section>

      <section class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
          <Star class="w-4 h-4 text-[#94492c]" /> 回访记录
        </h2>
        <div v-if="canSubmitCheckin" class="mb-4 rounded-2xl bg-[#94492c]/5 p-3 space-y-3">
          <textarea
            v-model="checkinForm.contentText"
            maxlength="500"
            rows="3"
            placeholder="记录今天的相处情况、饮食、精神状态等"
            class="w-full rounded-xl bg-white px-3 py-2 text-sm leading-6 outline-none resize-none focus:ring-2 focus:ring-[#94492c]/20"
          ></textarea>
          <div>
            <input id="checkin-media" type="file" accept="image/*,video/*" multiple class="hidden" @change="uploadCheckinMedia" />
            <label
              for="checkin-media"
              class="flex h-20 cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-[#94492c]/30 bg-white text-sm font-bold text-[#94492c]"
              :class="uploadingMedia ? 'pointer-events-none opacity-60' : ''"
            >
              <Camera class="w-4 h-4" />
              {{ uploadingMedia ? '媒体上传中...' : '上传图片/视频' }}
            </label>
            <div v-if="selectedMedia.length > 0" class="mt-3 grid grid-cols-3 gap-2">
              <div
                v-for="(media, index) in selectedMedia"
                :key="`${media.objectName}-${index}`"
                class="relative h-24 overflow-hidden rounded-xl bg-white"
              >
                <button
                  type="button"
                  class="block h-full w-full"
                  :aria-label="media.type === 'video' ? '预览待提交视频' : '预览待提交图片'"
                  @click="openDraftMediaPreview(index)"
                >
                  <video v-if="media.type === 'video'" :src="media.previewUrl" class="h-full w-full object-cover" muted preload="metadata"></video>
                  <img v-else :src="media.previewUrl" :alt="media.name || '待提交打卡图片'" class="h-full w-full object-cover" />
                  <span
                    v-if="media.type === 'video'"
                    class="absolute inset-0 flex items-center justify-center bg-black/20 text-white"
                  >
                    <PlayCircle class="h-7 w-7 fill-white/20" />
                  </span>
                </button>
                <button
                  type="button"
                  class="absolute right-1 top-1 flex h-7 w-7 items-center justify-center rounded-full bg-black/50 text-white"
                  @click="removeCheckinMedia(index)"
                >
                  <X class="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          </div>
          <div class="flex items-center gap-3">
            <span class="text-xs font-bold text-stone-500">状态评分</span>
            <input v-model.number="checkinForm.rating" type="range" min="1" max="5" class="flex-1 accent-[#94492c]" />
            <strong class="w-8 text-right text-sm text-[#94492c]">{{ checkinForm.rating }}分</strong>
          </div>
          <button
            type="button"
            class="w-full h-11 rounded-xl bg-[#94492c] text-white text-sm font-bold flex items-center justify-center gap-2 disabled:opacity-60"
            :disabled="submittingCheckin"
            @click="submitCheckin"
          >
            <Send class="w-4 h-4" />
            {{ submittingCheckin ? '正在提交...' : '提交打卡' }}
          </button>
        </div>
        <div v-if="detail.checkinList.length === 0" class="rounded-xl bg-stone-50 p-4 text-sm text-stone-400 text-center">
          暂无回访记录
        </div>
        <div v-else class="space-y-3">
          <article v-for="checkin in detail.checkinList" :key="checkin.id" class="rounded-xl bg-stone-50 p-3">
            <div class="flex items-center justify-between gap-3">
              <strong class="text-sm">{{ formatDate(checkin.checkAt) }}</strong>
              <span v-if="checkin.rating" class="text-xs text-[#94492c] font-bold">{{ checkin.rating }} 分</span>
            </div>
            <p class="mt-2 text-sm text-stone-600 leading-6">{{ checkin.contentText || '本次回访暂未填写文字内容。' }}</p>
            <p v-if="checkin.remark" class="mt-1 text-xs text-stone-400">{{ checkin.remark }}</p>
            <div v-if="checkinPhotos(checkin).length > 0" class="mt-3 grid grid-cols-3 gap-2">
              <button
                v-for="(photoUrl, index) in checkinPhotos(checkin)"
                :key="`${photoUrl}-${index}`"
                type="button"
                class="h-24 w-full overflow-hidden rounded-xl bg-stone-100 active:scale-95"
                aria-label="预览回访照片"
                @click="openCheckinMediaPreview(checkin, index)"
              >
                <img :src="photoUrl" alt="回访照片" class="h-full w-full object-cover" />
              </button>
            </div>
            <div v-if="checkinVideos(checkin).length > 0" class="mt-3 grid grid-cols-2 gap-2">
              <button
                v-for="(videoUrl, index) in checkinVideos(checkin)"
                :key="`${videoUrl}-${index}`"
                type="button"
                class="relative h-32 overflow-hidden rounded-xl bg-black active:scale-95"
                aria-label="预览回访视频"
                @click="openCheckinMediaPreview(checkin, checkinPhotos(checkin).length + index)"
              >
                <video :src="videoUrl" class="h-full w-full object-cover" muted playsinline preload="metadata"></video>
                <span class="absolute inset-0 flex items-center justify-center bg-black/25 text-white">
                  <PlayCircle class="h-8 w-8 fill-white/20" />
                </span>
              </button>
            </div>
          </article>
        </div>
      </section>

      <section class="bg-white rounded-2xl p-4">
        <h2 class="text-[16px] font-extrabold mb-4 flex items-center gap-2">
          <CalendarDays class="w-4 h-4 text-[#94492c]" /> 时间线
        </h2>
        <div class="space-y-4">
          <div v-for="history in detail.historyList" :key="history.id" class="relative pl-6">
            <span class="absolute left-0 top-1.5 w-2.5 h-2.5 rounded-full bg-[#94492c]"></span>
            <div class="text-sm font-bold">{{ history.toStatusText }}</div>
            <p class="mt-1 text-xs text-stone-500 leading-5">{{ history.operationNote || '状态已更新' }}</p>
            <p class="mt-1 text-[11px] text-stone-400">{{ formatDate(history.operationAt) }}</p>
          </div>
        </div>
      </section>
    </main>

    <div
      v-if="showCancelConfirm"
      class="fixed inset-0 z-50 flex items-end justify-center bg-black/45 px-4 pb-[calc(env(safe-area-inset-bottom)+16px)] pt-6"
      @click.self="closeCancelConfirm"
    >
      <section class="w-full max-w-md rounded-3xl bg-white p-5 shadow-[0_24px_70px_-28px_rgba(0,0,0,0.5)]">
        <div class="mb-4 flex items-start gap-3">
          <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-red-50 text-red-500">
            <RotateCcw class="h-5 w-5" />
          </div>
          <div class="min-w-0">
            <h2 class="text-[18px] font-extrabold text-[#1c1c19]">取消这次领养申请？</h2>
            <p class="mt-1 text-sm leading-6 text-stone-500">
              取消后本次申请会进入终止状态，后续如需再次申请，需要从宠物详情重新提交。
            </p>
          </div>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <button
            type="button"
            class="h-11 rounded-2xl bg-stone-100 text-sm font-bold text-stone-600 active:scale-[0.98]"
            :disabled="cancelling"
            @click="closeCancelConfirm"
          >
            先不取消
          </button>
          <button
            type="button"
            class="h-11 rounded-2xl bg-red-500 text-sm font-bold text-white active:scale-[0.98] disabled:opacity-60"
            :disabled="cancelling"
            @click="cancelApplication"
          >
            {{ cancelling ? '正在取消...' : '确认取消' }}
          </button>
        </div>
      </section>
    </div>
  </div>
</template>
