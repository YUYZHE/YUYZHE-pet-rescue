<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowLeft, HeartHandshake, ListFilter, Search } from 'lucide-vue-next';
import { getMyDonationRecordsApi } from '@/api/my';
import type { DonationRecord, DonationRecordPage } from '@/types/my';

const router = useRouter();

const loading = ref(false);
const records = ref<DonationRecord[]>([]);

const totalAmount = computed(() => records.value.reduce((sum, item) => sum + Number(item.amount || 0), 0));

const goBack = () => {
  router.back();
};

const loadRecords = async () => {
  try {
    loading.value = true;
    const res = await getMyDonationRecordsApi({ pageNo: 1, pageSize: 50 });
    if (res.code === 0 && res.data) {
      const page = res.data as DonationRecordPage;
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

onMounted(loadRecords);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    <header class="sticky top-0 z-50 bg-[#94492c] text-white pt-[env(safe-area-inset-top)]">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <span class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">爱心捐助记录</span>
      </div>

      <div class="px-6 pb-8 pt-4 flex flex-col items-center">
        <span class="text-white/80 text-[13px] font-medium">累计捐助爱心款</span>
        <div class="flex items-baseline gap-1 mt-2">
          <span class="text-sm opacity-90">¥</span>
          <span class="text-[40px] font-extrabold font-mono tracking-tighter">{{ totalAmount.toFixed(2) }}</span>
        </div>
        <p class="mt-4 rounded-full border border-white/20 bg-white/15 px-4 py-1.5 text-[12px] font-medium text-white/85">
          电子捐赠证明后续可由记录生成
        </p>
      </div>
    </header>

    <main class="px-4 py-4 -my-4 relative z-10 space-y-4">
      <div class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] min-h-[300px]">
        <div class="flex items-center justify-between mb-4 border-b border-stone-50 pb-3">
          <h2 class="text-[15px] font-bold text-[#1c1c19] flex items-center gap-1.5">
            <ListFilter class="w-4 h-4 text-[#94492c]" /> 捐助明细
          </h2>
          <span class="text-[12px] text-stone-400">共 {{ records.length }} 笔记录</span>
        </div>

        <div v-if="records.length" class="space-y-4">
          <div
            v-for="item in records"
            :key="item.id"
            class="flex items-center justify-between border-b border-stone-50 pb-4 last:border-0 last:pb-0"
          >
            <div class="flex items-start gap-3 min-w-0">
              <div class="w-10 h-10 bg-orange-50 text-orange-500 rounded-full flex items-center justify-center shrink-0">
                <HeartHandshake class="w-5 h-5" />
              </div>
              <div class="flex flex-col min-w-0">
                <span class="text-[14px] font-bold text-[#1c1c19] line-clamp-1">{{ item.campaignTitle }}</span>
                <span class="text-[12px] text-stone-400 mt-0.5">{{ formatDate(item.donateAt) }}</span>
              </div>
            </div>
            <span class="text-[16px] font-bold font-mono text-[#94492c] shrink-0">+{{ Number(item.amount).toFixed(2) }}元</span>
          </div>
        </div>

        <div v-else class="flex flex-col items-center justify-center py-20 text-stone-300">
          <Search class="w-12 h-12 mb-4 opacity-50" />
          <span class="text-[14px]">{{ loading ? '正在读取捐赠记录' : '暂无捐赠记录' }}</span>
        </div>
      </div>
    </main>
  </div>
</template>
