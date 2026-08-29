<script setup lang="ts">
import { ShieldAlert } from 'lucide-vue-next';
import { useRouter } from 'vue-router';

const router = useRouter();
</script>

<template>
  <div class="min-h-screen flex flex-col items-center justify-center bg-white px-8 text-center">
    <ShieldAlert class="w-20 h-20 text-[#94492c] mb-6" />
    <h1 class="text-2xl font-bold text-[#1c1c19] mb-2">抱歉，您无权访问</h1>
    <p class="text-[#54433d]/60 mb-8">您当前的角色权限不足以查看此页面，请联系管理员。</p>
    <button 
      @click="router.push('/')"
      class="px-8 py-3 bg-[#94492c] text-white rounded-full font-bold active:scale-95 transition-all"
    >
      返回首页
    </button>
  </div>
</template>
