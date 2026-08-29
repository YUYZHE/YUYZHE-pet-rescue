<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, Building2, Mail, MapPin, PawPrint, Phone } from 'lucide-vue-next';
import { getOrganizationDetailApi } from '@/api/organization';
import type { AppOrganizationDetail } from '@/types/animal';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const organization = ref<AppOrganizationDetail | null>(null);

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!Number.isFinite(id)) {
    router.replace('/');
    return;
  }
  try {
    loading.value = true;
    const res = await getOrganizationDetailApi(id);
    if (res.code === 0) {
      organization.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

onMounted(loadDetail);
</script>

<template>
  <div class="min-h-screen bg-stone-50 text-[#1c1c19] max-w-md mx-auto pb-10">
    <header class="sticky top-0 z-20 bg-white/95 backdrop-blur border-b border-stone-100 px-4 pt-[env(safe-area-inset-top)]">
      <div class="h-14 flex items-center justify-between">
        <button type="button" class="w-10 h-10 rounded-full bg-stone-100 flex items-center justify-center active:scale-95" @click="router.back()">
          <ArrowLeft class="w-5 h-5" />
        </button>
        <h1 class="text-base font-extrabold">机构详情</h1>
        <div class="w-10"></div>
      </div>
    </header>

    <main v-if="loading" class="p-6 text-center text-sm text-stone-400">
      正在读取机构信息...
    </main>

    <main v-else-if="organization" class="p-4 space-y-4">
      <section class="rounded-3xl bg-white p-5 shadow-[0_8px_24px_-18px_rgba(0,0,0,0.45)]">
        <div class="flex items-start gap-3">
          <div class="w-12 h-12 rounded-2xl bg-[#94492c]/10 text-[#94492c] flex items-center justify-center shrink-0">
            <Building2 class="w-6 h-6" />
          </div>
          <div class="min-w-0">
            <h2 class="text-xl font-black leading-tight">{{ organization.name }}</h2>
            <p class="mt-2 text-xs text-stone-500">{{ organization.type || '救助机构' }}</p>
          </div>
        </div>

        <div class="mt-5 grid grid-cols-2 gap-3">
          <div class="rounded-2xl bg-stone-50 p-3">
            <PawPrint class="w-4 h-4 text-[#94492c] mb-2" />
            <p class="text-[11px] text-stone-400">可领养动物</p>
            <strong class="text-lg">{{ organization.adoptableAnimalCount || 0 }}</strong>
          </div>
          <div class="rounded-2xl bg-stone-50 p-3">
            <MapPin class="w-4 h-4 text-[#56642b] mb-2" />
            <p class="text-[11px] text-stone-400">所在城市</p>
            <strong class="text-sm">{{ organization.city || '待确认' }}</strong>
          </div>
        </div>
      </section>

      <section class="rounded-3xl bg-white p-5">
        <h3 class="mb-3 text-[16px] font-extrabold">机构介绍</h3>
        <p class="text-sm leading-7 text-stone-600 whitespace-pre-wrap">
          {{ organization.introduction || '该机构暂未补充详细介绍，可通过联系方式进一步咨询。' }}
        </p>
      </section>

      <section class="rounded-3xl bg-white p-5">
        <h3 class="mb-3 text-[16px] font-extrabold">联系与地址</h3>
        <div class="space-y-3 text-sm">
          <div class="flex items-center gap-3 text-stone-700">
            <Phone class="w-4 h-4 text-stone-400" />
            <span>{{ organization.contactPhone || '联系电话待确认' }}</span>
          </div>
          <div class="flex items-center gap-3 text-stone-700">
            <Mail class="w-4 h-4 text-stone-400" />
            <span>{{ organization.contactEmail || '联系邮箱待确认' }}</span>
          </div>
          <div class="flex items-start gap-3 text-stone-700">
            <MapPin class="w-4 h-4 text-stone-400 mt-0.5" />
            <span>{{ [organization.province, organization.city, organization.address].filter(Boolean).join('') || '地址待确认' }}</span>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>
