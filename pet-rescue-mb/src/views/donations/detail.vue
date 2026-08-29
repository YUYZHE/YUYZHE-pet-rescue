<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, HeartHandshake, LoaderCircle } from 'lucide-vue-next';
import { donateToCampaignApi, getDonationCampaignDetailApi } from '@/api/donation';
import { useToast } from '@/composables/useToast';
import type { DonationCampaign } from '@/types/donation';

const route = useRoute();
const router = useRouter();
const { showToast } = useToast();

const loading = ref(false);
const donating = ref(false);
const campaign = ref<DonationCampaign | null>(null);
const footerRef = ref<HTMLElement | null>(null);
const footerHeight = ref(0);
let footerResizeObserver: ResizeObserver | null = null;
const form = reactive({
  amount: 20,
  remark: '',
  anonymous: false
});

const quickAmounts = [10, 20, 50, 100];

const progress = computed(() => {
  const value = campaign.value;
  if (!value || Number(value.targetAmount || 0) <= 0) return 0;
  return Math.min(100, Math.round((Number(value.raisedAmount || 0) / Number(value.targetAmount)) * 100));
});
const progressBarStyle = computed(() => ({
  width: `${progress.value > 0 ? Math.max(progress.value, 3) : 0}%`
}));
const footerSpacerStyle = computed(() => ({
  height: `${Math.max(footerHeight.value, 220) + 24}px`
}));

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!id) return;
  loading.value = true;
  try {
    const res = await getDonationCampaignDetailApi(id);
    if (res.code === 0) {
      campaign.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

const submitDonation = async () => {
  const value = campaign.value;
  if (!value || !value.donatable || donating.value) return;
  if (!form.amount || form.amount <= 0) {
    showToast({ message: '请输入有效金额', type: 'warning' });
    return;
  }
  donating.value = true;
  try {
    const res = await donateToCampaignApi(value.id, {
      amount: form.amount,
      paymentMethod: 'MOCK',
      remark: form.remark.trim() || undefined,
      anonymous: form.anonymous
    });
    if (res.code === 0) {
      showToast({ message: '模拟捐赠成功，感谢你的帮助', type: 'success' });
      await loadDetail();
    }
  } finally {
    donating.value = false;
  }
};

const formatDate = (value: string | null | undefined) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const goBack = () => {
  router.back();
};

const updateFooterHeight = () => {
  footerHeight.value = footerRef.value?.offsetHeight || 0;
};

const observeFooter = async () => {
  await nextTick();
  footerResizeObserver?.disconnect();
  if (!footerRef.value) return;
  updateFooterHeight();
  footerResizeObserver = new ResizeObserver(updateFooterHeight);
  footerResizeObserver.observe(footerRef.value);
};

watch(
  () => campaign.value?.id,
  () => {
    void observeFooter();
  },
  { flush: 'post' }
);

onMounted(async () => {
  await loadDetail();
  await observeFooter();
  window.addEventListener('resize', updateFooterHeight);
});

onBeforeUnmount(() => {
  footerResizeObserver?.disconnect();
  window.removeEventListener('resize', updateFooterHeight);
});
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans max-w-md mx-auto">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">捐助详情</h1>
      </div>
    </header>

    <main v-if="loading && !campaign" class="flex flex-col items-center justify-center py-24 text-stone-300">
      <LoaderCircle class="w-7 h-7 mb-3 animate-spin" />
      <span class="text-[14px]">正在读取捐助项目</span>
    </main>

    <main v-else-if="campaign">
      <div class="relative h-56 bg-stone-100">
        <img v-if="campaign.coverImage" :src="campaign.coverImage" :alt="campaign.title" class="h-full w-full object-cover" />
        <div v-else class="h-full w-full bg-[#94492c]/8 flex items-center justify-center text-[#94492c]">
          <HeartHandshake class="w-12 h-12" />
        </div>
        <span class="absolute left-4 top-4 rounded-full bg-white/90 px-3 py-1 text-[12px] font-black text-[#94492c]">
          {{ campaign.campaignTypeText }}
        </span>
      </div>

      <section class="rounded-b-3xl bg-white p-5">
        <h2 class="text-[22px] font-black leading-8">{{ campaign.title }}</h2>
        <p class="mt-1 text-[13px] font-bold text-stone-400">{{ campaign.organizationName }}</p>
        <p v-if="campaign.description" class="mt-4 rounded-2xl bg-[#94492c]/5 p-3 text-[13px] leading-6 text-[#6f3b28]">
          {{ campaign.description }}
        </p>
        <div class="mt-5">
          <div class="flex items-end justify-between">
            <div>
              <span class="text-[12px] font-bold text-stone-400">已筹金额</span>
              <p class="mt-1 text-[26px] font-black text-[#94492c]">¥{{ Number(campaign.raisedAmount || 0).toFixed(2) }}</p>
            </div>
            <div class="text-right text-[12px] font-bold text-stone-400">
              <p>目标 ¥{{ Number(campaign.targetAmount || 0).toFixed(2) }}</p>
              <p class="mt-1">{{ formatDate(campaign.endAt) }} 截止</p>
            </div>
          </div>
          <div class="mt-3">
            <div class="mb-1 flex items-center justify-between text-[11px] font-black text-stone-400">
              <span>筹款进度</span>
              <span>{{ progress }}%</span>
            </div>
            <div class="donation-progress-track">
              <div class="donation-progress-fill" :style="progressBarStyle"></div>
            </div>
          </div>
        </div>
      </section>

      <section class="m-4 rounded-3xl bg-white p-4">
        <h3 class="mb-3 text-[16px] font-black">项目说明</h3>
        <div v-if="campaign.contentHtml" class="rich-content text-[14px] leading-7 text-stone-700" v-html="campaign.contentHtml"></div>
        <p v-else class="text-[14px] leading-7 text-stone-500">机构暂未填写项目详情。</p>
      </section>

      <div class="donation-footer-spacer" :style="footerSpacerStyle" aria-hidden="true"></div>
    </main>

    <footer ref="footerRef" v-if="campaign" class="fixed left-1/2 -translate-x-1/2 bottom-0 z-40 w-full max-w-md rounded-t-3xl bg-white/95 px-4 pt-3 pb-[calc(env(safe-area-inset-bottom)+12px)] shadow-[0_-12px_30px_rgba(28,28,25,0.08)] backdrop-blur border-t border-stone-100">
      <div class="mb-3 grid grid-cols-4 gap-2">
        <button
          v-for="amount in quickAmounts"
          :key="amount"
          type="button"
          class="h-9 rounded-2xl text-[13px] font-black"
          :class="form.amount === amount ? 'bg-[#94492c] text-white' : 'bg-stone-100 text-stone-500'"
          @click="form.amount = amount"
        >
          ¥{{ amount }}
        </button>
      </div>
      <div class="mb-3 flex gap-2">
        <input v-model.number="form.amount" type="number" min="0.01" step="0.01" class="h-11 min-w-0 flex-1 rounded-2xl bg-stone-100 px-4 text-[14px] font-bold outline-none" />
        <label class="flex h-11 items-center gap-1.5 rounded-2xl bg-stone-100 px-3 text-[12px] font-bold text-stone-500">
          <input v-model="form.anonymous" type="checkbox" />
          匿名
        </label>
      </div>
      <input v-model="form.remark" maxlength="200" placeholder="留言给救助机构（选填）" class="mb-3 h-10 w-full rounded-2xl bg-stone-100 px-4 text-[13px] outline-none" />
      <button
        type="button"
        class="flex h-12 w-full items-center justify-center gap-2 rounded-2xl text-[15px] font-black active:scale-[0.98] disabled:opacity-60"
        :class="campaign.donatable ? 'bg-[#94492c] text-white' : 'bg-stone-100 text-stone-400'"
        :disabled="!campaign.donatable || donating"
        @click="submitDonation"
      >
        {{ donating ? '提交中' : campaign.donatable ? '模拟捐助' : '项目暂不可捐助' }}
      </button>
    </footer>
  </div>
</template>

<style scoped>
.rich-content {
  overflow-wrap: anywhere;
  word-break: break-word;
}

.rich-content :deep(img) {
  display: block;
  max-width: 100%;
  height: auto;
  border-radius: 16px;
  margin: 12px auto;
}

.rich-content :deep(p) {
  min-height: 1em;
  margin: 0 0 12px;
}

.rich-content :deep(ul),
.rich-content :deep(ol) {
  padding-left: 20px;
  margin: 0 0 12px;
}

.rich-content :deep(ul) {
  list-style: disc;
}

.rich-content :deep(ol) {
  list-style: decimal;
}

.rich-content :deep(h1),
.rich-content :deep(h2),
.rich-content :deep(h3) {
  margin: 14px 0 8px;
  color: #1c1c19;
  font-weight: 900;
  line-height: 1.35;
}

.rich-content :deep(blockquote) {
  margin: 12px 0;
  border-left: 4px solid #94492c;
  border-radius: 0 14px 14px 0;
  background: rgba(148, 73, 44, 0.06);
  padding: 10px 12px;
  color: #6f3b28;
}

.donation-progress-track {
  height: 10px;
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
