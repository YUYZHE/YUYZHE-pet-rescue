<script setup lang="ts">
import { Home, Compass, MessageSquare, User } from 'lucide-vue-next';
import { useRouter, useRoute } from 'vue-router';
import { useChatStore } from '@/stores/chat';

defineOptions({ name: 'DefaultLayout' });

const router = useRouter();
const route = useRoute();
const chatStore = useChatStore();

/**
 * 底部导航配置
 */
const navItems = [
  { name: '首页', path: '/', icon: Home },
  { name: '动态', path: '/community', icon: Compass },
  { name: '消息', path: '/message', icon: MessageSquare },
  { name: '我的', path: '/my', icon: User }, // 使用正确的路由，通过全局守卫控制登录
];

const navigateTo = (path: string) => {
  // 跳转完全交给全局路由守卫 (router/guard.ts) 来处理鉴权与重定向
  router.push(path);
};
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] flex flex-col pb-20">
    <!-- 主内容区域 -->
    <main class="flex-1">
      <router-view v-slot="{ Component, route }">
        <KeepAlive include="HomeView">
          <component v-if="route.meta.keepAlive" :is="Component" :key="route.name" />
        </KeepAlive>
        <transition v-if="!route.meta.keepAlive" name="fade" mode="out-in">
          <component :is="Component" :key="route.name" />
        </transition>
      </router-view>
    </main>

    <!-- 移动端底部 TabBar -->
    <nav class="fixed bottom-0 left-0 right-0 bg-white/80 backdrop-blur-lg border-t border-stone-100 px-6 py-3 flex justify-between items-center z-40">
      <button 
        v-for="item in navItems" 
        :key="item.name"
        @click="navigateTo(item.path)"
        class="relative flex flex-col items-center gap-1 transition-all active:scale-90"
        :class="route.path === item.path ? 'text-[#94492c]' : 'text-stone-400'"
      >
        <!-- 这里的 item.icon 都是组件类型，可直接传入 -->
        <component :is="item.icon" class="w-6 h-6" />
        <span
          v-if="item.path === '/message' && chatStore.unreadCount"
          class="nav-badge"
        >
          {{ chatStore.unreadCount > 99 ? '99+' : chatStore.unreadCount }}
        </span>
        <span class="text-[10px] font-bold">{{ item.name }}</span>
      </button>
    </nav>
  </div>
</template>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* 适配刘海屏 */
nav {
  padding-bottom: calc(0.75rem + env(safe-area-inset-bottom));
}

.nav-badge {
  position: absolute;
  top: -4px;
  right: -8px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: #94492c;
  color: #fff;
  font-size: 10px;
  font-weight: 800;
  line-height: 18px;
  box-shadow: 0 0 0 2px #fff;
}
</style>
