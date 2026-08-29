<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, CalendarDays, HeartHandshake, Image as ImageIcon, LoaderCircle, PlayCircle, Star } from 'lucide-vue-next';
import { getCommunityCheckinDetailApi } from '@/api/community';
import { useMediaPreview, type PreviewMediaItem } from '@/composables/useMediaPreview';
import type { CommunityCheckin } from '@/types/community';

const route = useRoute();
const router = useRouter();
const { openMediaPreview } = useMediaPreview();

const loading = ref(false);
const checkin = ref<CommunityCheckin | null>(null);

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=300&q=80';

const mediaItems = computed<PreviewMediaItem[]>(() => {
  const value = checkin.value;
  if (!value) return [];
  return [
    ...(value.photoUrls || []).map((url) => ({ type: 'image' as const, url, title: value.animalName || '回访照片' })),
    ...(value.videoUrls || []).map((url) => ({ type: 'video' as const, url, title: value.animalName || '回访视频', poster: value.animalCoverUrl }))
  ];
});

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!id) return;
  loading.value = true;
  try {
    const res = await getCommunityCheckinDetailApi(id);
    if (res.code === 0) {
      checkin.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

const goBack = () => {
  router.back();
};

const formatDate = (value: string | null | undefined) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const openPreview = (index: number) => {
  openMediaPreview(mediaItems.value, index);
};

onMounted(loadDetail);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10 max-w-md mx-auto">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">回访详情</h1>
      </div>
    </header>

    <main v-if="loading && !checkin" class="flex flex-col items-center justify-center py-24 text-stone-300">
      <LoaderCircle class="w-7 h-7 mb-3 animate-spin" />
      <span class="text-[14px]">正在读取回访</span>
    </main>

    <main v-else-if="checkin" class="px-4 py-4 space-y-4">
      <section class="rounded-3xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
        <div class="flex items-center gap-3">
          <img
            :src="checkin.animalCoverUrl || fallbackCover"
            :alt="checkin.animalName || '回访动物'"
            class="h-14 w-14 rounded-2xl object-cover bg-stone-100"
          />
          <div class="min-w-0 flex-1">
            <h2 class="truncate text-[18px] font-black">{{ checkin.animalName || '已领养动物' }}</h2>
            <p class="mt-1 truncate text-[12px] font-bold text-stone-400">
              {{ checkin.username || '爱心用户' }} 的回访记录
            </p>
          </div>
          <div v-if="checkin.rating" class="flex items-center gap-1 rounded-full bg-[#94492c]/10 px-2.5 py-1 text-[12px] font-black text-[#94492c]">
            <Star class="h-3.5 w-3.5 fill-current" />
            {{ checkin.rating }}
          </div>
        </div>

        <div class="mt-4 flex items-center gap-2 rounded-2xl bg-stone-50 px-3 py-2 text-[13px] font-bold text-stone-500">
          <CalendarDays class="h-4 w-4 text-stone-400" />
          {{ formatDate(checkin.checkAt) }}
        </div>
      </section>

      <section class="rounded-3xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
        <div class="mb-3 flex items-center gap-2 text-[#94492c]">
          <HeartHandshake class="h-5 w-5" />
          <h3 class="text-[16px] font-black text-[#1c1c19]">回访内容</h3>
        </div>
        <p class="whitespace-pre-wrap text-[14px] leading-7 text-stone-600">
          {{ checkin.contentText || '本次回访暂未填写文字内容。' }}
        </p>
      </section>

      <section v-if="mediaItems.length" class="rounded-3xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
        <div class="mb-3 flex items-center justify-between">
          <h3 class="text-[16px] font-black">图文视频</h3>
          <span class="text-[12px] font-bold text-stone-400">{{ mediaItems.length }} 个媒体</span>
        </div>

        <div class="grid grid-cols-3 gap-2">
          <button
            v-for="(media, index) in mediaItems"
            :key="`${media.type}-${media.url}`"
            type="button"
            class="relative aspect-square overflow-hidden rounded-2xl bg-stone-100"
            @click="openPreview(index)"
          >
            <img
              v-if="media.type === 'image'"
              :src="media.url"
              :alt="media.title || '回访照片'"
              class="h-full w-full object-cover"
              loading="lazy"
            />
            <video
              v-else
              :src="media.url"
              :poster="media.poster || undefined"
              class="h-full w-full object-cover"
              preload="metadata"
              muted
              playsinline
            ></video>
            <span class="absolute inset-0 grid place-items-center bg-black/0 text-white">
              <PlayCircle v-if="media.type === 'video'" class="h-8 w-8 drop-shadow" />
              <ImageIcon v-else class="h-0 w-0 opacity-0" />
            </span>
          </button>
        </div>
      </section>

      <section v-else class="rounded-3xl bg-white p-8 text-center text-stone-300">
        <ImageIcon class="mx-auto mb-3 h-10 w-10" />
        <p class="text-[13px]">本次回访暂无图片或视频</p>
      </section>
    </main>
  </div>
</template>
