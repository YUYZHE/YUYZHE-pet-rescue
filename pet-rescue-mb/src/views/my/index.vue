<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import {
  Settings,
  ChevronRight,
  FileText,
  HelpCircle,
  Camera,
  ClipboardSignature,
  CalendarCheck,
  Medal,
  Clock,
  HeartHandshake,
  Heart,
  Building2
} from 'lucide-vue-next';

import { useRouter } from 'vue-router';
import { useUserStore } from '@/stores/user';
import { getUserCenterInfoApi } from '@/api/user';
import type { UserCenterInfo } from '@/types/user';

const router = useRouter();
const userStore = useUserStore();

// UI 绑定的动态数据
const loading = ref(true);
const userInfo = ref<UserCenterInfo>({
  avatar: 'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&q=80&w=150&h=150', // 默认头像
  nickname: userStore.userInfo?.username || '爱心用户',
  isVerified: userStore.userInfo?.profileCompleted || false, 
  isVolunteer: false,
  stats: {
    volunteerHours: 0,
    donationAmount: 0,
    eventCount: 0,
    favoriteCount: 0
  }
});

// 计算属性：解决静态显示的 ID 问题
const displayId = computed(() => {
  return `UID: ${userStore.userInfo?.id || '--'}`;
});

// 对应数据的快捷统计（核心公益行为数据），通过计算属性绑定到动态 stats
const stats = computed(() => [
  { label: '志愿时长(h)', count: userInfo.value.stats.volunteerHours, icon: Clock, path: '/my/volunteer' }, // pr_volunteer.total_hours
  { label: '爱心捐助(元)', count: userInfo.value.stats.donationAmount, icon: HeartHandshake, path: '/my/donation' }, // pr_donation_record.amount 求和
  { label: '参与活动(次)', count: userInfo.value.stats.eventCount, icon: CalendarCheck, path: '/my/events' }, // pr_event_participant count
]);

// 挂载时发起局部请求获取真实统计数据
onMounted(async () => {
  if (!userStore.isLoggedIn) return; // 全局已拦截未登录情形，做个保险
  
  try {
    loading.value = true;
    const res = await getUserCenterInfoApi();
    if (res.code === 0 && res.data) {
      userInfo.value = {
        avatar: res.data.avatar || userInfo.value.avatar,
        nickname: res.data.nickname || userInfo.value.nickname,
        isVerified: res.data.isVerified,
        isVolunteer: res.data.isVolunteer,
        stats: res.data.stats
      };
    }
  } catch (error) {
    console.error('Failed to fetch user center stats:', error);
  } finally {
    loading.value = false;
  }
});

// 核心业务功能区（网格布局）- 统一使用品牌色系相关的暖色调
// 关联表：pr_adoption_application, pr_adoption_trial, pr_adoption_agreement, pr_adoption_checkin
const services = ref([
  { title: '申请进度', icon: FileText, desc: '排队与面谈', tab: 'apply' }, 
  { title: '试养记录', icon: Heart, desc: '试养阶段', tab: 'trial' }, 
  { title: '合同协议', icon: ClipboardSignature, desc: '签署状态', tab: 'agreement' }, 
  { title: '回访打卡', icon: Camera, desc: '回访记录', tab: 'checkin' }, 
]);

// 列表布局功能区 (非高频的申请项聚合列表)
// 梳理：去掉“关于”和“实名认证”，实名放到 Profile，关于放到 Settings，避免重复
const menuItems = computed(() => [
  { title: '志愿者中心', icon: Medal, desc: '排班与工时', path: '/my/volunteer' }, // pr_volunteer_application, pr_volunteer
  { title: '机构入驻申请', icon: Building2, desc: '申请开通机构端', path: '/my/organization-application' },
  { title: '我的活动', icon: CalendarCheck, desc: `${userInfo.value.stats.eventCount || 0}条报名记录`, path: '/my/events' }, // pr_event_participant
  { title: '我的关注', icon: Heart, desc: `${userInfo.value.stats.favoriteCount || 0}只毛孩子`, path: '/my/favorites' }, // pr_user_animal_interaction.favorite
  { title: '帮助指南与反馈', icon: HelpCircle, desc: '遇到问题', path: '/support' } // 客服、问题反馈
]);

const goToProfile = () => {
  router.push('/my/profile');
};

const goToSettings = () => {
  router.push('/my/settings');
};

// 通用路由跳转
const handleNav = (path?: string) => {
  if (path) router.push(path);
};

// 带不同 Tab 的领养跳转
const handleAdoptionNav = (tab: string) => {
  router.push({ path: '/my/adoption', query: { tab } });
};
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans">
    
    <!-- 1. Header 个人信息区域 -->
    <section class="relative pt-[max(3rem,env(safe-area-inset-top))] pb-8 px-6 bg-white overflow-hidden shadow-sm rounded-b-3xl">
      <div class="absolute inset-x-0 bottom-0 h-px bg-gradient-to-r from-transparent via-[#94492c]/15 to-transparent pointer-events-none"></div>

      <div class="relative z-10 flex items-center justify-between">
        <!-- 整个左侧成为一个可点击的热区，跳转个人主页编辑 -->
        <div @click="goToProfile" class="flex flex-1 items-center gap-4 cursor-pointer active:opacity-70 transition-opacity">
          <!-- 头像 -->
          <div class="w-16 h-16 rounded-full border-2 border-white shadow-md overflow-hidden bg-[#f8f9fa] shrink-0 relative">
            <img :src="userInfo.avatar || undefined" alt="Avatar" class="w-full h-full object-cover">
          </div>
          <!-- 信息 -->
          <div class="flex flex-col">
            <div class="flex items-center gap-2">
              <span class="text-[20px] font-bold tracking-tight text-[#1c1c19]">{{ userInfo.nickname }}</span>
            </div>
            <div class="flex flex-wrap items-center gap-1.5 mt-1 -ml-0.5">
              <span class="flex items-center gap-0.5 text-[10px] px-1.5 py-0.5 rounded-[4px] font-bold" :class="userInfo.isVerified ? 'bg-emerald-50 text-emerald-600' : 'bg-amber-50 text-amber-600'">
                {{ userInfo.isVerified ? '资料已完善' : '资料待完善' }}
              </span>
              <span v-if="userInfo.isVolunteer" class="flex items-center gap-0.5 text-[10px] bg-[#94492c]/10 text-[#94492c] px-1.5 py-0.5 rounded-[4px] font-bold">
                <Medal class="w-3 h-3" />志愿者
              </span>
              <span class="text-[12px] text-stone-400 font-medium">{{ displayId }}</span>
            </div>
          </div>
          <!-- 指示箭头 -->
          <ChevronRight class="w-5 h-5 text-stone-300 ml-auto mr-2" />
        </div>

        <!-- 设置按钮（不再放在列表里，放到右上角作为系统设置、退出登录的统一收口） -->
        <button @click="goToSettings" class="w-10 h-10 flex items-center justify-center rounded-full bg-stone-50 text-stone-600 hover:bg-stone-100 active:scale-95 transition-all">
          <Settings class="w-5 h-5" />
        </button>
      </div>
      
      <!-- 快捷统计：不再用杂色图标，改为与文字排布组合，更具 App 数据看板的高级感 -->
      <div class="mt-8 flex justify-between items-center bg-white rounded-2xl p-4 shadow-[0_4px_20px_-4px_rgba(0,0,0,0.04)] border border-stone-50 relative z-20 mx-1" :class="loading ? 'opacity-70' : ''">
        <div 
          v-for="(item, index) in stats" 
          :key="index" 
          @click="handleNav(item.path)"
          class="flex-1 flex flex-col items-center gap-1 active:opacity-70 transition-opacity cursor-pointer border-r border-stone-100 last:border-r-0"
        >
          <span class="text-[18px] font-bold tracking-tight text-[#1c1c19] font-mono">{{ item.count }}</span>
          <div class="flex items-center gap-1 text-[#54433d]/70">
            <component :is="item.icon" class="w-3 h-3" />
            <span class="text-[11px] font-medium">{{ item.label }}</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 保证页面底部有空间给底栏 -->
    <main class="px-4 py-6 space-y-5 pb-24">
      <!-- 2. 核心业务 - 领养相关网格 -->
      <div class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div class="flex items-center justify-between mb-4">
          <h2 class="text-[15px] font-bold text-[#1c1c19]">我的领养</h2>
        </div>
        <div class="grid grid-cols-4 gap-y-4">
          <div 
            v-for="(item, index) in services" 
            :key="index"
            @click="handleAdoptionNav(item.tab)"
            class="flex flex-col items-center gap-2 cursor-pointer active:scale-95 transition-all"
          >
            <div class="w-11 h-11 bg-[#94492c]/5 text-[#94492c] rounded-2xl flex items-center justify-center mb-1">
              <component :is="item.icon" class="w-[20px] h-[20px] stroke-[2.5]" />
            </div>
            <span class="text-[12px] font-bold text-[#1c1c19]">{{ item.title }}</span>
            <span class="text-[10px] text-stone-400">{{ item.desc }}</span>
          </div>
        </div>
      </div>

      <!-- 3. 设置相关 - 列表功能区 -->
      <div class="bg-white rounded-2xl overflow-hidden shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div 
          v-for="(menu, index) in menuItems" 
          :key="index"
          @click="handleNav(menu.path)"
          class="flex items-center justify-between p-4 active:bg-stone-50 transition-colors border-b border-stone-50 last:border-b-0 cursor-pointer"
        >
          <div class="flex items-center gap-3 text-[#1c1c19]">
            <component :is="menu.icon" class="w-[18px] h-[18px] text-stone-400" />
            <span class="text-[15px] font-medium">{{ menu.title }}</span>
          </div>
          <div class="flex items-center gap-2">
            <span 
              v-if="menu.desc" 
              class="text-[13px] text-stone-400"
            >
              {{ menu.desc }}
            </span>
            <ChevronRight class="w-4 h-4 text-stone-300" />
          </div>
        </div>
      </div>
    </main>

  </div>
</template>

<style scoped>
* {
  -webkit-tap-highlight-color: transparent;
}
</style>
