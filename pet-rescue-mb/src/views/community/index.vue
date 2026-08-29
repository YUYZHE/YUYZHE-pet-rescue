<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { CalendarDays, Clock, HeartHandshake, LoaderCircle, MapPin, Search, Star } from 'lucide-vue-next';
import { getCommunityCheckinPageApi } from '@/api/community';
import { getDonationCampaignPageApi } from '@/api/donation';
import { getEventPageApi } from '@/api/event';
import type { CommunityCheckin, CommunityCheckinPage } from '@/types/community';
import type { DonationCampaign, DonationCampaignPage } from '@/types/donation';
import type { AppEvent, AppEventPage } from '@/types/event';

const route = useRoute();
const router = useRouter();
const activeTab = ref<'all' | 'events' | 'donations' | 'checkins'>('all');
const loading = ref(false);
const events = ref<AppEvent[]>([]);
const donations = ref<DonationCampaign[]>([]);
const checkins = ref<CommunityCheckin[]>([]);

type FeedItem =
  | { kind: 'event'; time: string; event: AppEvent }
  | { kind: 'donation'; time: string; donation: DonationCampaign }
  | { kind: 'checkin'; time: string; checkin: CommunityCheckin };

const tabs = [
  { key: 'all', label: '推荐' },
  { key: 'events', label: '活动' },
  { key: 'donations', label: '捐助' },
  { key: 'checkins', label: '回访' }
] as const;

const feedItems = computed<FeedItem[]>(() => {
  const eventItems = events.value.map((event) => ({ kind: 'event' as const, time: event.startAt, event }));
  const donationItems = donations.value.map((donation) => ({ kind: 'donation' as const, time: donation.startAt, donation }));
  const checkinItems = checkins.value.map((checkin) => ({ kind: 'checkin' as const, time: checkin.checkAt, checkin }));
  if (activeTab.value === 'events') return eventItems;
  if (activeTab.value === 'donations') return donationItems;
  if (activeTab.value === 'checkins') return checkinItems;
  return [...eventItems, ...donationItems, ...checkinItems].sort((left, right) => new Date(right.time).getTime() - new Date(left.time).getTime());
});

const loadFeed = async () => {
  loading.value = true;
  try {
    const [eventRes, donationRes, checkinRes] = await Promise.all([
      getEventPageApi({ pageNo: 1, pageSize: 20 }),
      getDonationCampaignPageApi({ pageNo: 1, pageSize: 20 }),
      getCommunityCheckinPageApi({ pageNo: 1, pageSize: 20 })
    ]);
    if (eventRes.code === 0 && eventRes.data) {
      const page = eventRes.data as AppEventPage;
      events.value = page.records || [];
    }
    if (donationRes.code === 0 && donationRes.data) {
      const page = donationRes.data as DonationCampaignPage;
      donations.value = page.records || [];
    }
    if (checkinRes.code === 0 && checkinRes.data) {
      const page = checkinRes.data as CommunityCheckinPage;
      checkins.value = page.records || [];
    }
  } finally {
    loading.value = false;
  }
};

const goEventDetail = (id: number) => {
  void router.push(`/events/${id}`);
};

const goDonationDetail = (id: number) => {
  void router.push(`/donations/${id}`);
};

const goCheckinDetail = (id: number) => {
  void router.push(`/community/checkins/${id}`);
};

const formatDate = (value: string | null | undefined) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const eventTypeText = (eventType: number | null | undefined) => {
  if (eventType === 1) return '志愿服务';
  if (eventType === 2) return '领养宣传';
  return '普通公益';
};

const donationProgress = (item: DonationCampaign) => {
  const target = Number(item.targetAmount || 0);
  if (target <= 0) return 0;
  return Math.min(100, Math.round((Number(item.raisedAmount || 0) / target) * 100));
};

const donationProgressStyle = (item: DonationCampaign) => {
  const value = donationProgress(item);
  return { width: `${value > 0 ? Math.max(value, 3) : 0}%` };
};

onMounted(() => {
  const queryTab = route.query.tab;
  if (queryTab === 'events' || queryTab === 'donations' || queryTab === 'checkins') {
    activeTab.value = queryTab;
  }
  loadFeed();
});
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-24 max-w-md mx-auto">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center justify-between h-14 px-4">
        <h1 class="text-[20px] font-bold text-[#1c1c19]">动态</h1>
        <button class="text-[13px] font-bold text-[#94492c]" @click="loadFeed">刷新</button>
      </div>
      <div class="grid grid-cols-4 gap-2 px-4 pb-3">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          class="h-10 rounded-2xl text-[13px] font-bold transition-colors"
          :class="activeTab === tab.key ? 'bg-[#94492c] text-white' : 'bg-stone-100 text-stone-500'"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>
    </header>

    <main class="px-4 py-4 space-y-4">
      <div v-if="loading && feedItems.length === 0" class="flex flex-col items-center justify-center py-20 text-stone-300">
        <LoaderCircle class="w-7 h-7 mb-3 animate-spin" />
        <span class="text-[14px]">正在读取动态</span>
      </div>

      <div v-else-if="feedItems.length === 0" class="flex flex-col items-center justify-center py-20 text-stone-300">
        <Search class="w-12 h-12 mb-4 opacity-50" />
        <span class="text-[14px]">暂无动态</span>
      </div>

      <template v-for="item in feedItems" :key="`${item.kind}-${item.kind === 'event' ? item.event.id : item.kind === 'donation' ? item.donation.id : item.checkin.id}`">
        <article v-if="item.kind === 'event'" class="overflow-hidden rounded-3xl bg-white shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]" @click="goEventDetail(item.event.id)">
          <div class="relative h-40 bg-stone-100">
            <img v-if="item.event.coverImage" :src="item.event.coverImage" :alt="item.event.title" class="h-full w-full object-cover" loading="lazy" />
            <div v-else class="h-full w-full bg-[#94492c]/8 flex items-center justify-center text-[#94492c]">
              <CalendarDays class="w-10 h-10" />
            </div>
            <span class="absolute left-3 top-3 rounded-full bg-white/90 px-3 py-1 text-[12px] font-black text-[#94492c]">
              {{ item.event.eventTypeText || eventTypeText(item.event.eventType) }}
            </span>
            <span class="absolute right-3 top-3 rounded-full bg-black/45 px-3 py-1 text-[12px] font-black text-white">
              {{ item.event.statusText }}
            </span>
          </div>
          <div class="p-4">
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h2 class="truncate text-[17px] font-extrabold">{{ item.event.title }}</h2>
                <p class="mt-1 truncate text-[12px] font-medium text-stone-400">{{ item.event.organizationName }}</p>
              </div>
              <span class="shrink-0 rounded-full bg-stone-100 px-2.5 py-1 text-[11px] font-bold text-stone-500">
                {{ item.event.participantCount || 0 }}人报名
              </span>
            </div>
            <p class="mt-3 line-clamp-2 text-[13px] leading-6 text-stone-500">
              {{ item.event.description || '机构暂未填写活动摘要，点击查看详情。' }}
            </p>
            <div class="mt-3 space-y-1.5 text-[13px] text-stone-500">
              <div class="flex items-center gap-1.5">
                <Clock class="w-4 h-4 text-stone-400" />
                <span>{{ formatDate(item.event.startAt) }}</span>
              </div>
              <div class="flex items-center gap-1.5">
                <MapPin class="w-4 h-4 text-stone-400" />
                <span class="truncate">{{ item.event.location || '地点待通知' }}</span>
              </div>
            </div>
          </div>
        </article>

        <article v-else-if="item.kind === 'donation'" class="overflow-hidden rounded-3xl bg-white shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]" @click="goDonationDetail(item.donation.id)">
          <div class="relative h-36 bg-stone-100">
            <img v-if="item.donation.coverImage" :src="item.donation.coverImage" :alt="item.donation.title" class="h-full w-full object-cover" loading="lazy" />
            <div v-else class="h-full w-full bg-[#94492c]/8 flex items-center justify-center text-[#94492c]">
              <HeartHandshake class="w-10 h-10" />
            </div>
            <span class="absolute left-3 top-3 rounded-full bg-white/90 px-3 py-1 text-[12px] font-black text-[#94492c]">
              {{ item.donation.campaignTypeText }}
            </span>
            <span class="absolute right-3 top-3 rounded-full bg-black/45 px-3 py-1 text-[12px] font-black text-white">
              {{ item.donation.statusText }}
            </span>
          </div>
          <div class="p-4">
            <h2 class="truncate text-[17px] font-extrabold">{{ item.donation.title }}</h2>
            <p class="mt-1 truncate text-[12px] font-medium text-stone-400">{{ item.donation.organizationName }}</p>
            <p class="mt-3 line-clamp-2 text-[13px] leading-6 text-stone-500">
              {{ item.donation.description || '机构暂未填写项目摘要，点击查看详情。' }}
            </p>
            <div class="mt-4">
              <div class="flex items-end justify-between text-[12px] font-bold">
                <span class="text-[#94492c]">已筹 ¥{{ Number(item.donation.raisedAmount || 0).toFixed(2) }}</span>
                <span class="text-stone-400">{{ donationProgress(item.donation) }}% / 目标 ¥{{ Number(item.donation.targetAmount || 0).toFixed(2) }}</span>
              </div>
              <div class="donation-progress-track mt-2">
                <div class="donation-progress-fill" :style="donationProgressStyle(item.donation)"></div>
              </div>
            </div>
          </div>
        </article>

        <article
          v-else
          class="rounded-3xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)] active:scale-[0.99]"
          @click="goCheckinDetail(item.checkin.id)"
        >
          <div class="flex items-center gap-3">
            <div class="grid h-10 w-10 place-items-center rounded-2xl bg-[#94492c]/10 text-[#94492c]">
              <HeartHandshake class="h-5 w-5" />
            </div>
            <div class="min-w-0 flex-1">
              <h2 class="truncate text-[15px] font-extrabold">{{ item.checkin.username || '爱心用户' }} 的回访</h2>
              <p class="truncate text-[12px] text-stone-400">{{ item.checkin.animalName || '已领养动物' }} · {{ formatDate(item.checkin.checkAt) }}</p>
            </div>
            <span v-if="item.checkin.rating" class="inline-flex items-center gap-1 text-[12px] font-black text-[#94492c]">
              <Star class="h-3.5 w-3.5 fill-current" />{{ item.checkin.rating }}
            </span>
          </div>
          <p class="mt-3 text-[13px] leading-6 text-stone-600">
            {{ item.checkin.contentText || '本次回访暂未填写文字内容。' }}
          </p>
          <div v-if="item.checkin.photoUrls?.length" class="mt-3 grid grid-cols-3 gap-2">
            <img
              v-for="url in item.checkin.photoUrls.slice(0, 3)"
              :key="url"
              :src="url"
              alt="回访照片"
              class="aspect-square rounded-2xl object-cover"
              loading="lazy"
              @click.stop="goCheckinDetail(item.checkin.id)"
            />
          </div>
          <div v-if="item.checkin.videoUrls?.length" class="mt-3 rounded-2xl bg-stone-50 px-3 py-2 text-[12px] font-bold text-stone-500">
            含 {{ item.checkin.videoUrls.length }} 个视频，点击查看
          </div>
        </article>
      </template>
    </main>
  </div>
</template>

<style scoped>
.donation-progress-track {
  height: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: #f0ebe8;
  box-shadow: inset 0 0 0 1px rgba(148, 73, 44, 0.08);
}

.donation-progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #94492c, #c76f45);
  transition: width 0.25s ease;
}
</style>
