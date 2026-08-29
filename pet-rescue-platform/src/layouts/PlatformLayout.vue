<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessageBox } from 'element-plus';
import { logout as requestLogout } from '@/api/auth';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const activeMenu = computed(() => route.path);

async function handleLogout() {
  await ElMessageBox.confirm('确认退出平台管理端？', '退出登录', { type: 'warning' });
  await requestLogout(authStore.refreshToken).catch(() => undefined);
  authStore.logout();
  await router.replace({ name: 'login' });
}
</script>

<template>
  <div class="platform-shell">
    <aside class="platform-sidebar">
      <div class="brand">
        <span class="brand-mark">PR</span>
        <div>
          <strong>平台管理端</strong>
          <small>Pet Rescue</small>
        </div>
      </div>
      <el-menu :default-active="activeMenu" router class="side-menu">
        <el-menu-item index="/dashboard">工作台</el-menu-item>
        <el-menu-item index="/users">用户管理</el-menu-item>
        <el-menu-item index="/organizations">机构管理</el-menu-item>
        <el-menu-item index="/organization-applications">入驻审核</el-menu-item>
      </el-menu>
    </aside>

    <main class="platform-main">
      <header class="topbar">
        <div>
          <h1>{{ route.meta.title }}</h1>
          <p>平台管理员：{{ authStore.user?.username || '-' }}</p>
        </div>
        <el-button @click="handleLogout">退出登录</el-button>
      </header>
      <section class="content-panel">
        <RouterView />
      </section>
    </main>
  </div>
</template>
