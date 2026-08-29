<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  ArrowLeft,
  Building2,
  CalendarDays,
  ChevronRight,
  Heart,
  HeartHandshake,
  Image as ImageIcon,
  LoaderCircle,
  MapPin,
  MessageCircle,
  Phone,
  PlayCircle,
  Sparkles,
  ShieldCheck,
  Syringe,
  Weight,
  X
} from 'lucide-vue-next';
import {
  favoriteAnimalApi,
  getAnimalDetailApi,
  getAnimalDetailContextApi,
  recordAnimalInteractionApi,
  unfavoriteAnimalApi
} from '@/api/animal';
import { createAnimalConsultationApi } from '@/api/chat';
import { applyAdoptionApi, getActiveAdoptionByAnimalApi } from '@/api/my';
import { useLocationPreference } from '@/composables/useLocationPreference';
import { useMediaPreview, type PreviewMediaItem } from '@/composables/useMediaPreview';
import { useToast } from '@/composables/useToast';
import { useUserStore } from '@/stores/user';
import type { AppAnimalDetail, AppRecommendationExplanation } from '@/types/animal';
import type { AdoptionActiveResult } from '@/types/my';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const { showToast } = useToast();
const { openMediaPreview } = useMediaPreview();
const { locationParams } = useLocationPreference();

const loading = ref(false);
const submitting = ref(false);
const animal = ref<AppAnimalDetail | null>(null);
const recommendationExplanation = ref<AppRecommendationExplanation | null>(null);
const recommendationLoading = ref(false);
const activeMediaId = ref<number | null>(null);
const showApplySheet = ref(false);
const applyNote = ref('');
const activeApplication = ref<AdoptionActiveResult | null>(null);
const favoriteLoading = ref(false);
const isFavorited = ref(false);
const consulting = ref(false);

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=900&q=80';

const mediaItems = computed(() => {
  const list = animal.value?.mediaList?.filter((media) => Boolean(media.url)) || [];
  if (list.length > 0) return list;
  return [
    {
      id: -1,
      mediaType: 'image',
      url: animal.value?.coverUrl || fallbackCover,
      description: animal.value?.name || '宠物照片',
      isCover: 1
    }
  ];
});

const activeMedia = computed(() => {
  return mediaItems.value.find((media) => media.id === activeMediaId.value) || mediaItems.value[0];
});

const activeMediaUrl = computed(() => activeMedia.value?.url || animal.value?.coverUrl || fallbackCover);

const isVideoMedia = (mediaType: string | null | undefined) => {
  return (mediaType || '').toLowerCase().includes('video');
};

const activeMediaIsVideo = computed(() => isVideoMedia(activeMedia.value?.mediaType));

const previewMediaItems = computed<PreviewMediaItem[]>(() => {
  return mediaItems.value.map((media) => ({
    type: isVideoMedia(media.mediaType) ? 'video' : 'image',
    url: media.url || fallbackCover,
    title: media.description || animal.value?.name || '宠物媒体'
  }));
});

const hasActiveApplication = computed(() => Boolean(activeApplication.value?.active && activeApplication.value.applicationId));

const applyButtonText = computed(() => {
  if (hasActiveApplication.value) return '查看领养进度';
  if (animal.value?.status === 1) return '申请领养';
  return '暂不可申请';
});

const displayTags = computed(() => {
  if (!animal.value) return [];
  return [
    animal.value.sterilized === 1 ? '已绝育' : '未绝育',
    animal.value.vaccinationStatus || '疫苗待确认',
    animal.value.healthStatus || '健康待确认',
    animal.value.size || '体型待确认'
  ];
});

const recommendationTags = computed(() => {
  if (recommendationExplanation.value?.tags?.length) {
    return recommendationExplanation.value.tags;
  }
  if (!animal.value) return [];
  return [
    animal.value.species ? `${animal.value.species}类偏好` : '',
    animal.value.city ? `${animal.value.city}机构` : '',
    animal.value.size ? `${animal.value.size}体型` : ''
  ].filter(Boolean);
});

const recommendationHint = computed(() => {
  if (!userStore.isLoggedIn) {
    return '登录并完善领养偏好后，这里会展示个性化匹配原因。';
  }
  if (recommendationLoading.value) {
    return '正在读取推荐解释...';
  }
  if (recommendationExplanation.value?.reason) {
    return recommendationExplanation.value.reason;
  }
  return '当前宠物暂无专属推荐记录，可返回首页刷新推荐后再查看。';
});

const genderText = (gender: string | null | undefined) => {
  if (gender === 'M') return '男孩';
  if (gender === 'F') return '女孩';
  return '未知';
};

const formatDate = (value: string | null | undefined) => {
  if (!value) return '待确认';
  return value.replace('T', ' ').slice(0, 10);
};

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!Number.isFinite(id)) {
    router.replace('/');
    return;
  }
  try {
    loading.value = true;

    if (userStore.isLoggedIn) {
      try {
        const ctxRes = await getAnimalDetailContextApi(id, locationParams.value);
        if (ctxRes.code === 0 && ctxRes.data) {
          animal.value = ctxRes.data.animal;
          isFavorited.value = Boolean(ctxRes.data.favorited);
          activeApplication.value = ctxRes.data.activeApplication || null;
          recommendationExplanation.value = ctxRes.data.recommendationExplanation || null;
          const preferredMedia = ctxRes.data.animal.mediaList?.find((media) => media.isCover === 1 && media.url) || ctxRes.data.animal.mediaList?.find((media) => media.url);
          activeMediaId.value = preferredMedia?.id || -1;
          recordView(id);
          return;
        }
      } catch {
        // context 接口异常时回退到现有多接口逻辑
      }
    }

    // 未登录或 context 接口失败时的回退路径
    const res = await getAnimalDetailApi(id);
    if (res.code === 0 && res.data) {
      animal.value = res.data;
      const preferredMedia = res.data.mediaList?.find((media) => media.isCover === 1 && media.url) || res.data.mediaList?.find((media) => media.url);
      activeMediaId.value = preferredMedia?.id || -1;
      if (userStore.isLoggedIn) {
        await Promise.all([loadActiveApplication(res.data.id), loadFavoriteStatus(res.data.id)]);
        loadRecommendationExplanation(res.data.id);
      }
      recordView(res.data.id);
    }
  } finally {
    loading.value = false;
  }
};

const recordView = (animalId: number) => {
  if (!userStore.isLoggedIn) return;
  recordAnimalInteractionApi(animalId, 'view').catch(() => {
    // 浏览行为只服务推荐反馈，失败时不影响详情页阅读。
  });
};

const loadRecommendationExplanation = async (animalId: number) => {
  recommendationExplanation.value = null;
  if (!userStore.isLoggedIn) return;
  try {
    recommendationLoading.value = true;
    const { getAnimalRecommendationExplanationApi } = await import('@/api/animal');
    const res = await getAnimalRecommendationExplanationApi(animalId, locationParams.value);
    if (res.code === 0) {
      recommendationExplanation.value = res.data || null;
    }
  } catch {
    recommendationExplanation.value = null;
  } finally {
    recommendationLoading.value = false;
  }
};

const loadFavoriteStatus = async (animalId: number) => {
  isFavorited.value = false;
  if (!userStore.isLoggedIn) return;
  const { getFavoriteStatusApi } = await import('@/api/animal');
  const res = await getFavoriteStatusApi(animalId);
  if (res.code === 0) {
    isFavorited.value = Boolean(res.data);
  }
};

const loadActiveApplication = async (animalId: number) => {
  activeApplication.value = null;
  if (!userStore.isLoggedIn) return;
  const res = await getActiveAdoptionByAnimalApi(animalId);
  if (res.code === 0 && res.data) {
    activeApplication.value = res.data;
  }
};

const goBack = () => {
  router.back();
};

const toggleFavorite = async () => {
  if (!animal.value || favoriteLoading.value) return;
  if (!userStore.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }

  try {
    favoriteLoading.value = true;
    // 收藏行为会进入推荐行为表，既服务“我的关注”，也作为个性化推荐的强正向信号。
    const res = isFavorited.value ? await unfavoriteAnimalApi(animal.value.id) : await favoriteAnimalApi(animal.value.id);
    if (res.code === 0) {
      isFavorited.value = !isFavorited.value;
      showToast({
        message: isFavorited.value ? '已加入我的关注' : '已取消关注',
        type: 'success'
      });
    }
  } finally {
    favoriteLoading.value = false;
  }
};

const selectMedia = (mediaId: number) => {
  activeMediaId.value = mediaId;
};

const previewCurrentMedia = () => {
  const index = mediaItems.value.findIndex((media) => media.id === activeMedia.value?.id);
  openMediaPreview(previewMediaItems.value, index >= 0 ? index : 0);
};

const handleApply = () => {
  if (!animal.value) return;
  if (!userStore.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }
  if (hasActiveApplication.value && activeApplication.value?.applicationId) {
    router.push(`/my/adoption/${activeApplication.value.applicationId}`);
    return;
  }
  showApplySheet.value = true;
};

const handleConsult = async () => {
  if (!animal.value || consulting.value) return;
  if (!userStore.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }

  try {
    consulting.value = true;
    // 咨询会话由后端按“当前用户 + 宠物 + 机构”复用，避免多次点击生成重复会话。
    const res = await createAnimalConsultationApi(animal.value.id);
    if (res.code === 0 && res.data?.sessionId) {
      router.push(`/message/${res.data.sessionId}`);
    }
  } finally {
    consulting.value = false;
  }
};

const submitApply = async () => {
  if (!animal.value || submitting.value) return;
  try {
    submitting.value = true;
    const res = await applyAdoptionApi({
      animalId: animal.value.id,
      applyNote: applyNote.value.trim() || undefined
    });
    if (res.code === 0 && res.data) {
      showApplySheet.value = false;
      applyNote.value = '';
      showToast({
        message: res.data.duplicated ? '你已申请过，已为你打开领养进度' : '申请已提交，请等待机构审核',
        type: 'success'
      });
      router.push(`/my/adoption/${res.data.applicationId}`);
    }
  } finally {
    submitting.value = false;
  }
};

onMounted(loadDetail);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-28 max-w-md mx-auto">
    <div v-if="loading" class="min-h-screen flex items-center justify-center text-stone-400 text-sm">
      正在读取宠物详情...
    </div>

    <template v-else-if="animal">
      <header class="relative h-[380px] bg-stone-900 overflow-hidden">
        <button type="button" class="absolute inset-0 block w-full h-full text-left" aria-label="打开媒体预览" @click="previewCurrentMedia">
          <video
            v-if="activeMediaIsVideo"
            :key="activeMediaUrl"
            :src="activeMediaUrl"
            class="w-full h-full object-cover"
            muted
            playsinline
            preload="metadata"
          ></video>
          <img v-else :src="activeMediaUrl" :alt="animal.name" class="w-full h-full object-cover" />
        </button>
        <div class="pointer-events-none absolute inset-0 bg-gradient-to-b from-black/45 via-black/5 to-black/70"></div>

        <div class="absolute top-0 left-0 right-0 pt-[env(safe-area-inset-top)] px-4">
          <div class="h-14 flex items-center justify-between">
            <button type="button" class="w-10 h-10 rounded-full bg-black/25 backdrop-blur text-white flex items-center justify-center active:scale-95" @click="goBack">
              <ArrowLeft class="w-5 h-5" />
            </button>
            <span class="px-3 py-1 rounded-full bg-white/90 text-[#94492c] text-xs font-bold shadow-sm">{{ animal.statusText }}</span>
          </div>
        </div>

        <div class="pointer-events-none absolute left-0 right-0 bottom-0 p-5 text-white">
          <div class="mb-4 flex items-center justify-between gap-3">
            <div
              v-if="activeMedia?.description"
              class="min-w-0 rounded-full bg-black/28 backdrop-blur px-3 py-1.5 text-xs text-white/90 truncate"
            >
              {{ activeMedia.description }}
            </div>
            <div class="ml-auto shrink-0 rounded-full bg-black/28 backdrop-blur px-3 py-1.5 text-xs text-white/90 flex items-center gap-1.5">
              <PlayCircle v-if="activeMediaIsVideo" class="w-3.5 h-3.5" />
              <ImageIcon v-else class="w-3.5 h-3.5" />
              {{ mediaItems.length }} 个媒体
            </div>
          </div>
          <div class="flex items-end justify-between gap-4">
            <div class="min-w-0">
              <h1 class="text-[34px] leading-none font-black truncate">{{ animal.name }}</h1>
              <p class="mt-2 text-white/85 text-sm">{{ animal.breed || animal.species || '救助动物' }} · {{ animal.ageText || '年龄未知' }} · {{ genderText(animal.gender) }}</p>
            </div>
            <div class="text-right shrink-0">
              <span class="block text-[11px] text-white/70">浏览</span>
              <strong class="text-lg font-black">{{ animal.viewCount || 0 }}</strong>
            </div>
          </div>
        </div>
      </header>

      <main class="px-4 -mt-5 relative z-10 space-y-4">
        <section v-if="mediaItems.length > 1" class="bg-white rounded-2xl p-3 shadow-[0_8px_24px_-18px_rgba(0,0,0,0.45)]">
          <div class="flex gap-2 overflow-x-auto hide-scrollbar">
            <button
              v-for="media in mediaItems"
              :key="media.id"
              type="button"
              class="relative w-20 h-20 rounded-xl overflow-hidden bg-stone-100 border-2 shrink-0 active:scale-95"
              :class="activeMedia?.id === media.id ? 'border-[#94492c]' : 'border-transparent'"
              :aria-label="isVideoMedia(media.mediaType) ? '查看视频' : '查看图片'"
              @click="selectMedia(media.id)"
            >
              <video
                v-if="isVideoMedia(media.mediaType)"
                :src="media.url || fallbackCover"
                class="w-full h-full object-cover"
                muted
                preload="metadata"
              ></video>
              <img v-else :src="media.url || fallbackCover" :alt="media.description || animal.name" class="w-full h-full object-cover" />
              <span
                v-if="isVideoMedia(media.mediaType)"
                class="absolute inset-0 bg-black/25 text-white flex items-center justify-center"
              >
                <PlayCircle class="w-7 h-7 fill-white/25" />
              </span>
            </button>
          </div>
        </section>

        <section class="bg-white rounded-2xl p-4 shadow-[0_8px_24px_-18px_rgba(0,0,0,0.45)]">
          <div class="flex flex-wrap gap-2">
            <span
              v-for="tag in displayTags"
              :key="tag"
              class="px-3 py-1.5 rounded-full bg-[#94492c]/5 text-[#94492c] text-xs font-bold border border-[#94492c]/10"
            >
              {{ tag }}
            </span>
          </div>

          <div class="grid grid-cols-3 gap-2 mt-4">
            <div class="rounded-xl bg-stone-50 p-3">
              <Weight class="w-4 h-4 text-stone-400 mb-2" />
              <p class="text-[11px] text-stone-400">体重</p>
              <strong class="text-sm">{{ animal.weightKg ? `${animal.weightKg}kg` : '待确认' }}</strong>
            </div>
            <div class="rounded-xl bg-stone-50 p-3">
              <CalendarDays class="w-4 h-4 text-stone-400 mb-2" />
              <p class="text-[11px] text-stone-400">救助日期</p>
              <strong class="text-sm">{{ formatDate(animal.rescueDate) }}</strong>
            </div>
            <div class="rounded-xl bg-stone-50 p-3">
              <Syringe class="w-4 h-4 text-stone-400 mb-2" />
              <p class="text-[11px] text-stone-400">疫苗</p>
              <strong class="text-sm line-clamp-1">{{ animal.vaccinationStatus || '待确认' }}</strong>
            </div>
          </div>
        </section>

        <section class="bg-white rounded-2xl p-4 shadow-[0_8px_24px_-18px_rgba(0,0,0,0.45)]">
          <div class="mb-3 flex items-start justify-between gap-3">
            <div>
              <h2 class="flex items-center gap-2 text-[16px] font-extrabold">
                <Sparkles class="w-4 h-4 text-[#94492c]" /> 为什么推荐它
              </h2>
              <p class="mt-1 text-xs text-stone-400">基于你的偏好、互动记录和当前浏览位置生成。</p>
            </div>
            <div
              v-if="recommendationExplanation?.matchPercent"
              class="rounded-2xl bg-[#94492c]/10 px-3 py-2 text-right text-[#94492c]"
            >
              <span class="block text-[10px] font-bold">匹配度</span>
              <strong class="text-lg leading-none font-black">{{ recommendationExplanation.matchPercent }}%</strong>
            </div>
          </div>

          <p class="text-[13px] leading-6 text-stone-600">{{ recommendationHint }}</p>

          <div v-if="recommendationTags.length" class="mt-3 flex flex-wrap gap-2">
            <span
              v-for="tag in recommendationTags"
              :key="tag"
              class="rounded-full bg-[#56642b]/10 px-3 py-1.5 text-xs font-bold text-[#56642b]"
            >
              {{ tag }}
            </span>
          </div>

          <div v-if="recommendationExplanation?.dimensions?.length" class="mt-4 space-y-3">
            <div
              v-for="(dimension, index) in recommendationExplanation.dimensions"
              :key="dimension.key || dimension.name || `dimension-${index}`"
              class="rounded-2xl bg-stone-50 p-3"
            >
              <div class="mb-2 flex items-center justify-between gap-3">
                <strong class="text-sm text-[#1c1c19]">{{ dimension.name || '匹配维度' }}</strong>
                <span class="text-xs font-black text-[#94492c]">{{ dimension.matchPercent || 0 }}%</span>
              </div>
              <div class="mb-2 h-1.5 overflow-hidden rounded-full bg-stone-200">
                <div class="h-full rounded-full bg-[#94492c]" :style="{ width: `${dimension.matchPercent || 0}%` }"></div>
              </div>
              <p class="text-xs leading-5 text-stone-500">{{ dimension.reason }}</p>
            </div>
          </div>
        </section>

        <section class="bg-white rounded-2xl p-4">
          <h2 class="text-[16px] font-extrabold mb-3">救助故事</h2>
          <p class="text-[14px] leading-7 text-stone-600">
            {{ animal.intakeReason || '这只小伙伴正在等待补充更完整的救助故事。你可以先查看基础信息，并联系机构进一步了解它的性格和照护需求。' }}
          </p>
        </section>

        <section class="bg-white rounded-2xl p-4">
          <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
            <ShieldCheck class="w-4 h-4 text-[#56642b]" /> 健康与照护
          </h2>
          <div class="space-y-3 text-sm text-stone-600">
            <div class="flex justify-between gap-4">
              <span class="text-stone-400">健康状态</span>
              <strong class="text-right text-[#1c1c19]">{{ animal.healthStatus || '待确认' }}</strong>
            </div>
            <div class="flex justify-between gap-4">
              <span class="text-stone-400">最近检查</span>
              <strong class="text-right text-[#1c1c19]">{{ formatDate(animal.latestHealthRecord?.examinationDate) }}</strong>
            </div>
            <div v-if="animal.latestHealthRecord?.healthDetails" class="rounded-xl bg-stone-50 p-3 leading-6">
              {{ animal.latestHealthRecord.healthDetails }}
            </div>
          </div>
        </section>

        <section class="bg-white rounded-2xl p-4">
          <h2 class="text-[16px] font-extrabold mb-3 flex items-center gap-2">
            <Building2 class="w-4 h-4 text-[#94492c]" /> 救助机构
          </h2>
          <button
            type="button"
            class="w-full space-y-3 text-left active:opacity-75"
            @click="animal.organizationId && router.push({ name: 'organizationDetail', params: { id: animal.organizationId } })"
          >
            <div>
              <h3 class="text-[15px] font-bold">{{ animal.organizationName || '救助机构' }}</h3>
              <p class="text-xs text-stone-500 mt-1 flex items-center gap-1">
                <MapPin class="w-3 h-3" /> {{ animal.city || '城市待确认' }} {{ animal.address || '' }}
              </p>
            </div>
            <p v-if="animal.introduction" class="text-[13px] leading-6 text-stone-500">{{ animal.introduction }}</p>
            <div v-if="animal.contactPhone" class="flex items-center justify-between rounded-xl bg-stone-50 px-3 py-3">
              <span class="text-sm flex items-center gap-2"><Phone class="w-4 h-4 text-stone-400" /> {{ animal.contactPhone }}</span>
              <ChevronRight class="w-4 h-4 text-stone-300" />
            </div>
          </button>
        </section>
      </main>

      <footer class="fixed left-1/2 -translate-x-1/2 bottom-0 z-40 w-full max-w-md bg-white/95 backdrop-blur border-t border-stone-100 px-4 pt-3 pb-[calc(env(safe-area-inset-bottom)+12px)]">
        <div class="flex gap-2">
          <button
            type="button"
            class="h-12 w-[78px] rounded-2xl bg-stone-100 text-[#94492c] text-[13px] font-extrabold flex items-center justify-center gap-1.5 active:scale-[0.98] disabled:opacity-70"
            :aria-label="isFavorited ? '取消关注' : '关注宠物'"
            :disabled="favoriteLoading"
            @click="toggleFavorite"
          >
            <LoaderCircle v-if="favoriteLoading" class="w-4 h-4 animate-spin" />
            <Heart v-else class="w-4 h-4" :class="isFavorited ? 'fill-[#94492c]' : 'fill-transparent'" />
            {{ isFavorited ? '已关注' : '关注' }}
          </button>
          <button
            type="button"
            class="h-12 w-[88px] rounded-2xl bg-[#56642b]/10 text-[#56642b] text-[13px] font-extrabold flex items-center justify-center gap-1.5 active:scale-[0.98] disabled:opacity-70"
            :disabled="consulting"
            @click="handleConsult"
          >
            <LoaderCircle v-if="consulting" class="w-4 h-4 animate-spin" />
            <MessageCircle v-else class="w-4 h-4" />
            咨询
          </button>
          <button
            type="button"
            class="flex-1 h-12 rounded-2xl bg-[#94492c] text-white text-[15px] font-extrabold flex items-center justify-center gap-2 active:scale-[0.98] disabled:bg-stone-300"
            :disabled="animal.status !== 1 && !hasActiveApplication"
            @click="handleApply"
          >
            <HeartHandshake class="w-5 h-5" />
            {{ applyButtonText }}
          </button>
        </div>
      </footer>

      <div v-if="showApplySheet" class="fixed inset-0 z-50 bg-black/45 flex items-end justify-center" @click.self="showApplySheet = false">
        <section class="w-full max-w-md bg-white rounded-t-3xl px-5 pt-4 pb-[calc(env(safe-area-inset-bottom)+20px)]">
          <div class="flex items-center justify-between mb-4">
            <div>
              <h2 class="text-[18px] font-extrabold">申请领养 {{ animal.name }}</h2>
              <p class="text-xs text-stone-400 mt-1">机构会根据你的说明和后续沟通安排审核。</p>
            </div>
            <button type="button" class="w-9 h-9 rounded-full bg-stone-100 flex items-center justify-center" @click="showApplySheet = false">
              <X class="w-4 h-4" />
            </button>
          </div>

          <textarea
            v-model="applyNote"
            maxlength="300"
            rows="5"
            class="w-full rounded-2xl bg-stone-50 border border-stone-100 p-3 text-sm outline-none focus:border-[#94492c]/40"
            placeholder="可以简单写写你的居住情况、养宠经验、想领养它的原因"
          ></textarea>
          <div class="flex justify-between items-center mt-2 text-xs text-stone-400">
            <span>申请提交后可在我的领养进度查看状态</span>
            <span>{{ applyNote.length }}/300</span>
          </div>

          <button
            type="button"
            class="mt-4 w-full h-12 rounded-2xl bg-[#94492c] text-white text-[15px] font-extrabold disabled:bg-stone-300"
            :disabled="submitting"
            @click="submitApply"
          >
            {{ submitting ? '正在提交...' : '确认提交' }}
          </button>
        </section>
      </div>
    </template>
  </div>
</template>

<style scoped>
.hide-scrollbar {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.hide-scrollbar::-webkit-scrollbar {
  display: none;
}
</style>
