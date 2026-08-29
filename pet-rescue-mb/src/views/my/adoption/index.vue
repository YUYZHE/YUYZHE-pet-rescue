<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ArrowLeft, Clock, MapPin, Search } from 'lucide-vue-next';
import { getMyAdoptionRecordsApi } from '@/api/my';
import type { AdoptionRecord, AdoptionRecordPage } from '@/types/my';

const router = useRouter();
const route = useRoute();

const tabs = [
  { key: 'apply', name: '申请排队' },
  { key: 'trial', name: '试养阶段' },
  { key: 'agreement', name: '合同签署' },
  { key: 'checkin', name: '结案/回访' }
];

type AdoptionTabKey = (typeof tabs)[number]['key'];

const normalizeTab = (value: unknown): AdoptionTabKey => {
  return typeof value === 'string' && tabs.some((item) => item.key === value)
    ? value as AdoptionTabKey
    : 'apply';
};

const activeTab = ref<AdoptionTabKey>(normalizeTab(route.query.tab));
const loading = ref(false);
const records = ref<AdoptionRecord[]>([]);

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&q=80&w=200&h=200';

const goBack = () => {
  router.back();
};

const loadRecords = async () => {
  try {
    loading.value = true;
    const res = await getMyAdoptionRecordsApi({ pageNo: 1, pageSize: 30, tab: activeTab.value });
    if (res.code === 0 && res.data) {
      const page = res.data as AdoptionRecordPage;
      records.value = page.records || [];
    }
  } finally {
    loading.value = false;
  }
};

const formatDate = (value: string | null) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const genderText = (gender: string | null) => {
  if (gender === 'M') return '公';
  if (gender === 'F') return '母';
  return '未知';
};

const openDetail = (item: AdoptionRecord) => {
  router.push(`/my/adoption/${item.applicationId}`);
};

onMounted(loadRecords);

watch(activeTab, loadRecords);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="flex-1 text-[17px] font-bold text-center pl-2">领养进度</h1>
        <div class="w-10"></div>
      </div>

      <div class="flex items-center px-4 overflow-x-auto no-scrollbar">
        <div
          v-for="tab in tabs"
          :key="tab.key"
          @click="activeTab = tab.key"
          class="relative flex-1 text-center py-3 text-[14px] font-medium transition-colors cursor-pointer"
          :class="activeTab === tab.key ? 'text-[#94492c] font-bold' : 'text-stone-500'"
        >
          {{ tab.name }}
          <div
            v-if="activeTab === tab.key"
            class="absolute bottom-0 left-1/2 -translate-x-1/2 w-6 h-1 bg-[#94492c] rounded-t-full"
          ></div>
        </div>
      </div>
    </header>

    <main class="px-4 py-6 space-y-4">
      <div v-if="records.length === 0" class="flex flex-col items-center justify-center py-20 text-stone-300">
        <Search class="w-12 h-12 mb-4 opacity-50" />
        <span class="text-[14px]">{{ loading ? '正在读取领养记录' : '暂无相关记录' }}</span>
      </div>

      <button
        v-for="item in records"
        :key="item.applicationId"
        type="button"
        class="w-full text-left bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] active:scale-[0.99] transition-transform"
        @click="openDetail(item)"
      >
        <div class="flex justify-between items-start mb-3 pb-3 border-b border-stone-50">
          <div class="flex items-center gap-1.5 text-[12px] text-stone-400 font-medium">
            <Clock class="w-3.5 h-3.5" />
            <span>申请时间: {{ formatDate(item.applyAt) }}</span>
          </div>
          <span class="text-[12px] bg-orange-100 text-orange-600 px-2 py-0.5 rounded text-center">
            {{ item.currentStatusText }}
          </span>
        </div>
        <div class="flex gap-4">
          <div class="w-20 h-20 rounded-xl bg-stone-100 shrink-0 overflow-hidden">
            <img :src="item.animalCoverUrl || fallbackCover" class="w-full h-full object-cover" alt="">
          </div>
          <div class="flex flex-col flex-1 min-w-0">
            <h3 class="text-[16px] font-bold text-[#1c1c19] truncate">{{ item.animalName || '动物信息待补充' }}</h3>
            <span class="text-[12px] text-stone-500 mt-1 flex items-center gap-1 min-w-0">
              <MapPin class="w-3 h-3 shrink-0" />
              <span class="truncate">{{ item.organizationName }}</span>
            </span>
            <div class="flex flex-wrap gap-1.5 mt-auto">
              <span class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
                {{ item.animalSterilized === 1 ? '已绝育' : '绝育情况待确认' }}
              </span>
              <span class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
                {{ item.animalSize || '体型待补充' }}
              </span>
              <span class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
                {{ genderText(item.animalGender) }}
              </span>
            </div>
          </div>
        </div>

        <div v-if="activeTab !== 'apply'" class="mt-3 pt-3 border-t border-stone-50 text-[12px] text-stone-500">
          <span v-if="activeTab === 'trial'">试养周期：{{ formatDate(item.trialStartAt) }} 至 {{ formatDate(item.trialEndAt) }}</span>
          <span v-else-if="activeTab === 'agreement'">协议状态：{{ item.agreementSignStatus === 1 ? '已签署' : '待签署' }}</span>
          <span v-else>回访记录：{{ item.checkinCount }} 次</span>
        </div>
      </button>
    </main>
  </div>
</template>
