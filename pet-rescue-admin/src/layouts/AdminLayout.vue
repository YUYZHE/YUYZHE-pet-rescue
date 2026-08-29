<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  Bell,
  Building2,
  CalendarDays,
  ContactRound,
  ChevronLeft,
  ChevronRight,
  ChevronsUpDown,
  ClipboardList,
  Gauge,
  HandCoins,
  HeartHandshake,
  LogOut,
  MessageSquareText,
  PawPrint,
  UserCog,
  UsersRound
} from 'lucide-vue-next';
import { ElNotification } from 'element-plus';
import { logoutApi } from '@/api/auth';
import { getChatSessionPageApi } from '@/api/chat';
import { useAppStore } from '@/stores/app';
import { useAuthStore } from '@/stores/auth';
import type { AdminOrganization } from '@/types/auth';
import type { ChatSession } from '@/types/chat';
import { ChatSocketClient } from '@/utils/chatSocket';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const appStore = useAppStore();
const chatUnreadCount = ref(0);
const socketClient = ref<ChatSocketClient | null>(null);
let chatNotice: ReturnType<typeof ElNotification> | null = null;

/* ========== 菜单 ========== */
const orgMenus = [
  { routeName: 'orgDashboard', path: '/dashboard', label: '工作台', icon: Gauge },
  { routeName: 'orgAdoptions', path: '/adoptions', label: '领养申请', icon: ClipboardList },
  { routeName: 'orgChats', path: '/chats', label: '咨询会话', icon: MessageSquareText },
  { routeName: 'orgVolunteers', path: '/volunteers', label: '志愿者管理', icon: UsersRound },
  { routeName: 'orgStaff', path: '/staff', label: '人员管理', icon: UserCog, managerOnly: true },
  { routeName: 'orgOrganizationProfile', path: '/organization-profile', label: '机构资料', icon: ContactRound },
  { routeName: 'orgEvents', path: '/events', label: '活动管理', icon: CalendarDays },
  { routeName: 'orgDonations', path: '/donations', label: '捐赠项目', icon: HandCoins },
  { routeName: 'orgAnimals', path: '/animals', label: '宠物管理', icon: PawPrint },
  { routeName: 'orgCheckins', path: '/checkins', label: '回访管理', icon: HeartHandshake }
];

const visibleOrgMenus = computed(() => orgMenus.filter((item) => !item.managerOnly || authStore.canManageStaff));

const activeMenu = computed(() => {
  const path = route.path;
  for (const menu of visibleOrgMenus.value) {
    if (path.startsWith(menu.path)) return menu.path;
  }
  return '';
});

/* ========== 面包屑 ========== */
const breadcrumbs = computed(() => {
  const metaBreadcrumb = route.meta.breadcrumb as string[] | undefined;
  return metaBreadcrumb || [(route.meta.title as string) || '工作台'];
});

/* ========== 机构 ========== */
const pageTitle = computed(() => (route.meta.title as string) || '益宠后台');
const accountName = computed(() => authStore.userInfo?.username || authStore.userInfo?.phone || '管理员');
const currentOrg = computed(() => authStore.currentOrganization);
const orgList = computed(() => authStore.organizations);

const switchOrg = (org: AdminOrganization) => {
  if (org.id === authStore.currentOrganizationId) return;
  authStore.setCurrentOrg(org.id);
  router.replace('/dashboard');
};

const loadChatUnreadCount = async () => {
  const organizationId = authStore.currentOrganizationId;
  if (!authStore.isLoggedIn || !organizationId) {
    chatUnreadCount.value = 0;
    return;
  }
  const res = await getChatSessionPageApi({
    organizationId,
    pageNo: 1,
    pageSize: 100,
    status: 1
  }).catch(() => null);
  const records = res?.data?.records || [];
  chatUnreadCount.value = records.reduce((total, item) => total + Number(item.unreadCount || 0), 0);
};

const openChatCenter = () => {
  router.push('/chats');
};

const showChatNotice = (session: ChatSession) => {
  if (route.path.startsWith('/chats')) return;
  chatNotice?.close();
  chatNotice = ElNotification({
    title: '新的咨询消息',
    message: `${session.userName || `用户 #${session.userId}`}：${session.lastMessagePreview || '发来一条新消息'}`,
    type: 'info',
    duration: 5000,
    position: 'top-right',
    onClick: () => {
      chatNotice?.close();
      router.push(`/chats/${session.sessionId}?orgId=${session.organizationId}`);
    },
    onClose: () => {
      chatNotice = null;
    }
  });
};

const resetChatSocket = () => {
  chatNotice?.close();
  socketClient.value?.disconnect();
  socketClient.value = null;
};

const connectChatSocket = () => {
  if (socketClient.value || !authStore.accessToken) return;
  socketClient.value = new ChatSocketClient({
    token: authStore.accessToken,
    tokenName: authStore.tokenName,
    tokenPrefix: authStore.tokenPrefix,
    scope: 'org',
    onSession: (event) => {
      const session = event?.session as ChatSession | undefined;
      if (!session || session.organizationId !== authStore.currentOrganizationId) return;
      if (Number(session.unreadCount || 0) > 0) {
        showChatNotice(session);
      }
      void loadChatUnreadCount();
    }
  });
  socketClient.value.connect();
};

/* ========== 退出 ========== */
const handleLogout = async () => {
  const refreshToken = authStore.refreshToken;
  resetChatSocket();
  authStore.logout();
  await logoutApi(refreshToken).catch(() => undefined);
  await router.replace({ name: 'login' });
};

onMounted(() => {
  void loadChatUnreadCount();
  connectChatSocket();
});

onBeforeUnmount(resetChatSocket);

watch(
  () => [authStore.accessToken, authStore.currentOrganizationId],
  () => {
    resetChatSocket();
    void loadChatUnreadCount();
    connectChatSocket();
  }
);
</script>

<template>
  <el-container class="admin-shell">
    <!-- ==================== 侧边栏 ==================== -->
    <el-aside :width="appStore.sidebarCollapsed ? '64px' : '232px'" class="admin-sidebar">
      <!-- 品牌区 -->
      <div class="brand-block" :class="{ collapsed: appStore.sidebarCollapsed }">
        <img
          class="brand-logo"
          src="/favicon-96x96.png"
          alt="益宠机构端"
          :style="{ width: appStore.sidebarCollapsed ? '28px' : '36px', height: appStore.sidebarCollapsed ? '28px' : '36px' }"
        />
        <div v-show="!appStore.sidebarCollapsed" class="brand-text">
          <h1>益宠机构端</h1>
          <p>领养救助业务工作台</p>
        </div>
      </div>

      <!-- 菜单 -->
      <el-menu
        :default-active="activeMenu"
        :collapse="appStore.sidebarCollapsed"
        router
        class="admin-menu"
      >
        <el-menu-item
          v-for="item in visibleOrgMenus"
          :key="item.routeName"
          :index="item.path"
        >
          <component :is="item.icon" class="menu-icon" :size="18" />
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>

      <!-- 收起按钮 -->
      <button class="collapse-btn" @click="appStore.toggleSidebar()">
        <ChevronLeft v-if="!appStore.sidebarCollapsed" :size="16" />
        <ChevronRight v-else :size="16" />
        <span v-show="!appStore.sidebarCollapsed">收起</span>
      </button>
    </el-aside>

    <!-- ==================== 右侧容器 ==================== -->
    <el-container>
      <!-- ==================== 顶部栏 ==================== -->
      <el-header class="admin-header" height="auto">
        <!-- 面包屑行 -->
        <div class="header-row">
          <div class="header-left">
            <el-breadcrumb separator="›">
              <el-breadcrumb-item v-for="(item, idx) in breadcrumbs" :key="idx">
                {{ item }}
              </el-breadcrumb-item>
            </el-breadcrumb>
            <h2 class="page-title">{{ pageTitle }}</h2>
          </div>
          <div class="header-actions">
            <!-- 机构切换 -->
            <el-dropdown v-if="orgList.length > 1" trigger="click" @command="switchOrg">
              <button class="org-switcher">
                <Building2 :size="15" />
                <span class="org-switcher__name">{{ currentOrg?.name || '选择机构' }}</span>
                <ChevronsUpDown :size="13" />
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-for="org in orgList"
                    :key="org.id"
                    :command="org"
                    :class="{ 'is-active': org.id === authStore.currentOrganizationId }"
                  >
                    <span class="org-dropdown-item">
                      <span>{{ org.name }}</span>
                      <span v-if="org.id === authStore.currentOrganizationId" class="current-dot" />
                    </span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-tag v-else type="success" effect="plain">
              <Building2 :size="14" />
              {{ currentOrg?.name || '机构管理员' }}
            </el-tag>

            <!-- 通知 -->
            <el-badge :value="chatUnreadCount > 99 ? '99+' : chatUnreadCount" :hidden="!chatUnreadCount">
              <el-button circle @click="openChatCenter">
                <Bell :size="18" />
              </el-button>
            </el-badge>

            <!-- 用户下拉菜单 -->
            <el-dropdown trigger="click">
              <button class="user-btn">
                <span class="user-avatar">{{ accountName.charAt(0) }}</span>
                <span class="user-name">{{ accountName }}</span>
                <ChevronsUpDown :size="12" />
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="handleLogout">
                    <LogOut :size="14" />
                    退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>

      <!-- ==================== 主内容区 ==================== -->
      <el-main class="admin-main">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
/* ===================================================
   外壳
   =================================================== */
.admin-shell {
  height: 100vh;
  min-width: 960px;
  background: #f5f7fb;
  overflow: hidden;
}

/* ===================================================
   侧边栏
   =================================================== */
.admin-sidebar {
  position: relative;
  border-right: 1px solid #e5e9f2;
  background: #14213d;
  color: #fff;
  transition: width 0.22s ease;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 品牌 */
.brand-block {
  height: 72px;
  padding: 16px 14px;
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid rgb(255 255 255 / 10%);
}

.brand-block.collapsed {
  justify-content: center;
  padding: 16px 0;
}

.brand-logo {
  border-radius: 8px;
  flex-shrink: 0;
  transition: width 0.22s ease, height 0.22s ease;
}

.brand-text {
  min-width: 0;
  white-space: nowrap;
}

.brand-text h1 {
  margin: 0;
  font-size: 17px;
  line-height: 24px;
}

.brand-text p {
  margin: 2px 0 0;
  color: rgb(255 255 255 / 60%);
  font-size: 12px;
}

/* 菜单 */
.admin-menu {
  flex: 1;
  border-right: 0;
  background: transparent;
  padding-top: 4px;
}

.admin-menu :deep(.el-menu-item) {
  height: 44px;
  margin: 4px 12px;
  border-radius: 8px;
  color: rgb(255 255 255 / 72%);
}

.admin-menu :deep(.el-menu-item.is-active),
.admin-menu :deep(.el-menu-item:hover) {
  background: rgb(255 255 255 / 12%);
  color: #fff;
}

/* Element Plus collapse 模式下调整 */
.admin-menu.el-menu--collapse {
  width: auto;
}

.admin-menu.el-menu--collapse :deep(.el-menu-item) {
  padding: 0 !important;
  display: flex;
  justify-content: center;
}

.menu-icon {
  margin-right: 10px;
}

.admin-menu.el-menu--collapse .menu-icon {
  margin-right: 0;
}

/* 收起按钮 */
.collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 44px;
  margin: 8px 12px 12px;
  border: 0;
  border-radius: 8px;
  background: rgb(255 255 255 / 6%);
  color: rgb(255 255 255 / 55%);
  font-size: 12px;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
  flex-shrink: 0;
}

.collapse-btn:hover {
  background: rgb(255 255 255 / 12%);
  color: rgb(255 255 255 / 85%);
}

/* ===================================================
   顶部栏
   =================================================== */
.admin-header {
  padding: 0;
  border-bottom: 1px solid #e5e9f2;
  background: #fff;
}

.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 56px;
  padding: 0 20px;
  gap: 16px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

/* 面包屑 */
.header-left :deep(.el-breadcrumb) {
  font-size: 12px;
  white-space: nowrap;
}

.header-left :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: #6b7280;
  font-weight: 500;
}

.page-title {
  margin: 0;
  color: #111827;
  font-size: 16px;
  font-weight: 700;
  line-height: 24px;
  white-space: nowrap;
  padding-left: 14px;
  border-left: 1px solid #e5e9f2;
}

/* 右侧操作区 */
.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

/* 机构切换按钮 */
.org-switcher {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 12px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #f8fafc;
  color: #1f2933;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.org-switcher:hover {
  border-color: #c4cad6;
  box-shadow: 0 4px 12px rgb(15 23 42 / 4%);
}

.org-switcher__name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 机构下拉项 */
.org-dropdown-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 160px;
}

.current-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #22c55e;
  margin-left: auto;
}

.is-active {
  color: #14213d;
  font-weight: 700;
}

/* 用户按钮 */
.user-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 10px 0 4px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #f8fafc;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.user-btn:hover {
  border-color: #c4cad6;
  box-shadow: 0 4px 12px rgb(15 23 42 / 4%);
}

.user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: grid;
  place-items: center;
  background: #14213d;
  color: #f4a261;
  font-size: 13px;
  font-weight: 800;
  flex-shrink: 0;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* Element Plus 标签内嵌 */
.header-actions :deep(.el-tag__content) {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

/* ===================================================
   主内容
   =================================================== */
.admin-main {
  padding: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.admin-main > :deep(.el-scrollbar) {
  flex: 1;
  min-height: 0;
}

/* 让页面组件能填满 main 高度 */
.admin-main :deep(.el-scrollbar__view) {
  height: 100%;
}
</style>
