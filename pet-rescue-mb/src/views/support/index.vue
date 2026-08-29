<script setup lang="ts">
import { useRouter } from 'vue-router';
import { ArrowLeft, MessageCircleQuestion } from 'lucide-vue-next';

const router = useRouter();

const goBack = () => {
  router.back();
};
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">帮助与反馈</h1>
      </div>
    </header>

    <main class="px-4 py-6">
      <section class="bg-white rounded-2xl p-5 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div class="w-12 h-12 rounded-2xl bg-[#94492c]/10 text-[#94492c] flex items-center justify-center mb-4">
          <MessageCircleQuestion class="w-6 h-6" />
        </div>
        <h2 class="text-[17px] font-bold">常见问题</h2>
        <div class="mt-4 space-y-4 text-[14px] text-stone-600 leading-6">
          <p>领养申请提交后，救助机构会按初审、预约面谈、试养和确认领养推进流程。</p>
          <p>关注动物会记录为推荐行为，用于后续匹配度和推荐理由优化。</p>
          <p>若资料、领养或账号信息有误，请先在个人资料和设置页检查并更新。</p>
        </div>
      </section>
    </main>
  </div>
</template>
