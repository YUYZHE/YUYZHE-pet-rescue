<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowLeft, CalendarDays, Clock, LoaderCircle, MapPin, Search, Ticket } from 'lucide-vue-next';
import { getMyEventRecordsApi } from '@/api/my';
import type { EventRecord, EventRecordPage } from '@/types/my';

const router = useRouter();

const loading = ref(false);
const records = ref<EventRecord[]>([]);
const activeTab = ref<'active' | 'history'>('active');

const activeRecords = computed(() => records.value.filter((item) => item.participantStatus === 0 || item.participantStatus === 1));
const historyRecords = computed(() => records.value.filter((item) => item.participantStatus === 2 || item.participantStatus === 3));
const visibleRecords = computed(() => activeTab.value === 'active' ? activeRecords.value : historyRecords.value);

const tabs = [
  { key: 'active', label: '报名中', count: activeRecords },
  { key: 'history', label: '历史记录', count: historyRecords }
] as const;

const loadRecords = async () => {
  loading.value = true;
  try {
    const res = await getMyEventRecordsApi({ pageNo: 1, pageSize: 50 });
    if (res.code === 0 && res.data) {
      const page = res.data as EventRecordPage;
      records.value = page.records || [];
    }
  } finally {
    loading.value = false;
  }
};

const goBack = () => {
  router.back();
};

const goDetail = (item: EventRecord) => {
  if (item.eventId) {
    void router.push(`/events/${item.eventId}`);
  }
};

const goCommunity = () => {
  void router.push('/community');
};

const formatDate = (value: string | null) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const statusClass = (status: number | null) => {
  if (status === 0) return 'bg-amber-50 text-amber-600';
  if (status === 1) return 'bg-emerald-50 text-emerald-600';
  if (status === 2) return 'bg-red-50 text-red-500';
  if (status === 3) return 'bg-[#94492c]/10 text-[#94492c]';
  return 'bg-stone-100 text-stone-500';
};

const eventTypeText = (eventType: number | null | undefined) => {
  if (eventType === 1) return '志愿服务';
  if (eventType === 2) return '领养宣传';
  return '普通公益';
};

onMounted(loadRecords);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10 max-w-md mx-auto">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">我的活动</h1>
        <button class="ml-auto text-[13px] font-bold text-[#94492c]" @click="loadRecords">刷新</button>
      </div>

      <div class="grid grid-cols-2 gap-2 px-4 pb-3">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          class="h-10 rounded-2xl text-[14px] font-bold transition-colors"
          :class="activeTab === tab.key ? 'bg-[#94492c] text-white' : 'bg-stone-100 text-stone-500'"
          @click="activeTab = tab.key"
        >
          {{ tab.label }} {{ tab.count.value.length }}
        </button>
      </div>
    </header>

    <main class="px-4 py-4 space-y-4">
      <section class="grid grid-cols-3 gap-3">
        <div class="rounded-2xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
          <span class="text-[11px] font-bold text-stone-400">待审核</span>
          <strong class="mt-1 block text-[24px] font-black">{{ records.filter((item) => item.participantStatus === 0).length }}</strong>
        </div>
        <div class="rounded-2xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
          <span class="text-[11px] font-bold text-stone-400">已通过</span>
          <strong class="mt-1 block text-[24px] font-black">{{ records.filter((item) => item.participantStatus === 1).length }}</strong>
        </div>
        <div class="rounded-2xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)]">
          <span class="text-[11px] font-bold text-stone-400">已参加</span>
          <strong class="mt-1 block text-[24px] font-black">{{ records.filter((item) => item.participantStatus === 3).length }}</strong>
        </div>
      </section>

      <div v-if="loading && !records.length" class="flex flex-col items-center justify-center py-20 text-stone-300">
        <LoaderCircle class="w-7 h-7 mb-3 animate-spin" />
        <span class="text-[14px]">正在读取活动记录</span>
      </div>

      <div v-else-if="visibleRecords.length === 0" class="flex flex-col items-center justify-center rounded-3xl bg-white py-20 text-stone-300">
        <Search class="w-12 h-12 mb-4 opacity-50" />
        <span class="text-[14px]">{{ activeTab === 'active' ? '暂无报名中的活动' : '暂无历史活动记录' }}</span>
        <button class="mt-4 rounded-2xl bg-[#94492c] px-5 py-2.5 text-[13px] font-black text-white" @click="goCommunity">
          去动态看看
        </button>
      </div>

      <article
        v-for="item in visibleRecords"
        :key="item.id"
        class="rounded-3xl bg-white p-4 shadow-[0_8px_24px_-22px_rgba(0,0,0,0.45)] active:scale-[0.99]"
        @click="goDetail(item)"
      >
        <div class="flex items-center justify-between gap-3">
          <span class="rounded-full px-2.5 py-1 text-[12px] font-bold" :class="statusClass(item.participantStatus)">
            {{ item.participantStatusText }}
          </span>
          <span class="text-[12px] text-stone-400">报名于 {{ formatDate(item.joinedAt) }}</span>
        </div>

        <h2 class="mt-3 text-[17px] font-extrabold leading-6">{{ item.title || '活动信息待补充' }}</h2>
        <p class="mt-1 text-[12px] font-bold text-[#94492c]">
          {{ item.eventTypeText || eventTypeText(item.eventType) }}
        </p>

        <div class="mt-3 space-y-1.5 text-[13px] text-stone-500">
          <div class="flex items-center gap-1.5">
            <Clock class="w-4 h-4 text-stone-400" />
            <span>{{ formatDate(item.startAt) }} - {{ formatDate(item.endAt) }}</span>
          </div>
          <div class="flex items-center gap-1.5">
            <MapPin class="w-4 h-4 text-stone-400" />
            <span class="truncate">{{ item.location || '地点待通知' }}</span>
          </div>
        </div>

        <div class="mt-4 flex items-center justify-between border-t border-stone-50 pt-3">
          <div class="flex items-center gap-1.5 text-[12px] font-bold text-stone-400">
            <CalendarDays class="h-4 w-4" />
            {{ item.eventStatus === 2 ? '活动已结束' : '以机构审核为准' }}
          </div>
          <div class="flex items-center gap-1 text-[12px] font-bold text-[#94492c]">
            <Ticket class="w-4 h-4" />
            查看详情
          </div>
        </div>
      </article>
    </main>
  </div>
</template>
