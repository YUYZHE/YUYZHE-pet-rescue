<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowRight, LogOut } from 'lucide-vue-next';
import { logoutApi } from '@/api/auth';
import { useAuthStore } from '@/stores/auth';
import type { AdminOrganization } from '@/types/auth';

const router = useRouter();
const authStore = useAuthStore();

const orgs = computed(() => authStore.organizations);

/** 根据机构名生成头像背景色 */
const avatarColor = (name: string): string => {
  const colors = ['#f4a261', '#2a9d8f', '#e76f51', '#264653', '#8ecae6', '#e9c46a'];
  let hash = 0;
  for (let i = 0; i < name.length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash);
  }
  return colors[Math.abs(hash) % colors.length];
};

/** 进入所选机构的工作台 */
const enterOrg = (org: AdminOrganization) => {
  authStore.setCurrentOrg(org.id);
  router.replace('/dashboard');
};

/** 退出登录 */
const handleLogout = async () => {
  const token = authStore.refreshToken;
  authStore.logout();
  await logoutApi(token).catch(() => undefined);
  router.replace({ name: 'login' });
};

/** 机构名首字 */
const firstChar = (name: string) => name.charAt(0);
</script>

<template>
  <main class="select-page">
    <div class="select-card">
      <!-- 品牌头部 -->
      <div class="brand">
        <img class="brand-logo" src="/favicon-96x96.png" alt="益宠机构端" />
        <h1>益宠机构端</h1>
        <p>选择要进入的机构工作台</p>
      </div>

      <!-- 机构列表 -->
      <div class="org-list">
        <button
          v-for="org in orgs"
          :key="org.id"
          class="org-item"
          @click="enterOrg(org)"
        >
          <span
            class="org-avatar"
            :style="{ background: avatarColor(org.name) }"
          >
            {{ firstChar(org.name) }}
          </span>
          <span class="org-body">
            <strong class="org-name">{{ org.name }}</strong>
            <span class="org-meta">
              <template v-if="org.province || org.city">
                {{ [org.province, org.city].filter(Boolean).join('·') }}
              </template>
              <span v-if="org.type" class="org-type">{{ org.type }}</span>
              <span v-if="org.roleTypeText" class="org-role">{{ org.roleTypeText }}</span>
            </span>
          </span>
          <ArrowRight :size="18" class="org-arrow" />
        </button>
      </div>

      <!-- 退出入口 -->
      <button class="exit-link" @click="handleLogout">
        <LogOut :size="14" />
        退出登录
      </button>
    </div>
  </main>
</template>

<style scoped>
.select-page {
  min-height: 100vh;
  min-width: 600px;
  display: grid;
  place-items: center;
  background:
    linear-gradient(135deg, rgb(17 31 56 / 94%), rgb(30 83 87 / 90%)),
    url('@/assets/hero.png') center / cover;
}

.select-card {
  width: 480px;
  max-width: 90vw;
  padding: 40px 36px 32px;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 32px 80px rgb(15 23 42 / 28%);
}

/* 品牌头部 */
.brand {
  text-align: center;
  margin-bottom: 32px;
}

.brand-logo {
  width: 56px;
  height: 56px;
  margin: 0 auto 16px;
  border-radius: 14px;
  display: block;
}

.brand h1 {
  margin: 0;
  color: #14213d;
  font-size: 22px;
  font-weight: 800;
  line-height: 30px;
}

.brand p {
  margin: 6px 0 0;
  color: #8a94a6;
  font-size: 14px;
}

/* 机构列表 */
.org-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.org-item {
  width: 100%;
  padding: 16px 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  border: 1px solid #e5e9f2;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
  text-align: left;
}

.org-item:hover {
  border-color: #c4cad6;
  box-shadow: 0 8px 24px rgb(15 23 42 / 6%);
}

.org-avatar {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 18px;
  font-weight: 800;
  flex-shrink: 0;
}

.org-body {
  flex: 1;
  min-width: 0;
}

.org-name {
  display: block;
  color: #111827;
  font-size: 15px;
  font-weight: 700;
  line-height: 22px;
}

.org-meta {
  display: block;
  margin-top: 3px;
  color: #6b7280;
  font-size: 12px;
}

.org-type {
  display: inline-block;
  margin-left: 8px;
  padding: 1px 7px;
  border-radius: 4px;
  background: #f1f5f9;
  color: #475569;
  font-size: 11px;
  font-weight: 600;
}

.org-role {
  display: inline-block;
  margin-left: 8px;
  padding: 1px 7px;
  border-radius: 4px;
  background: #ecfdf5;
  color: #047857;
  font-size: 11px;
  font-weight: 600;
}

.org-arrow {
  flex-shrink: 0;
  color: #c4cad6;
  transition: color 0.18s ease;
}

.org-item:hover .org-arrow {
  color: #14213d;
}

/* 退出 */
.exit-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 28px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #8a94a6;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.18s ease;
}

.exit-link:hover {
  color: #e76f51;
}
</style>
