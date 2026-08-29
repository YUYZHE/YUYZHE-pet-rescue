import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

declare module 'vue-router' {
  interface RouteMeta {
    title?: string;
    public?: boolean;
    roles?: string[];
    permissions?: string[];
    hidden?: boolean;
    keepAlive?: boolean;
    breadcrumb?: string[];
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/index.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/select-org',
    name: 'selectOrg',
    component: () => import('@/views/org/select/index.vue'),
    meta: { title: '选择机构' }
  },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'orgDashboard',
        component: () => import('@/views/org/dashboard/index.vue'),
        meta: { title: '机构工作台', roles: ['org_admin'], breadcrumb: ['工作台'] }
      },
      {
        path: 'adoptions',
        name: 'orgAdoptions',
        component: () => import('@/views/org/adoptions/index.vue'),
        meta: { title: '领养申请', roles: ['org_admin'], breadcrumb: ['领养申请'] }
      },
      {
        path: 'adoptions/:id',
        name: 'orgAdoptionDetail',
        component: () => import('@/views/org/adoptions/detail.vue'),
        meta: { title: '申请详情', roles: ['org_admin'], hidden: true, breadcrumb: ['领养申请', '申请详情'] }
      },
      {
        path: 'chats',
        name: 'orgChats',
        component: () => import('@/views/org/chats/index.vue'),
        meta: { title: '咨询会话', roles: ['org_admin'], breadcrumb: ['咨询会话'] }
      },
      {
        path: 'chats/:sessionId',
        name: 'orgChatDetail',
        component: () => import('@/views/org/chats/detail.vue'),
        meta: { title: '会话详情', roles: ['org_admin'], hidden: true, breadcrumb: ['咨询会话', '会话详情'] }
      },
      {
        path: 'volunteers',
        name: 'orgVolunteers',
        component: () => import('@/views/org/volunteers/index.vue'),
        meta: { title: '志愿者管理', roles: ['org_admin'], breadcrumb: ['志愿者管理'] }
      },
      {
        path: 'staff',
        name: 'orgStaff',
        component: () => import('@/views/org/staff/index.vue'),
        meta: { title: '人员管理', roles: ['org_admin'], breadcrumb: ['人员管理'] }
      },
      {
        path: 'organization-profile',
        name: 'orgOrganizationProfile',
        component: () => import('@/views/org/organization-profile/index.vue'),
        meta: { title: '机构资料', roles: ['org_admin'], breadcrumb: ['机构资料'] }
      },
      {
        path: 'events',
        name: 'orgEvents',
        component: () => import('@/views/org/events/index.vue'),
        meta: { title: '活动管理', roles: ['org_admin'], breadcrumb: ['活动管理'] }
      },
      {
        path: 'events/create',
        name: 'orgEventCreate',
        component: () => import('@/views/org/events/edit.vue'),
        meta: { title: '新建活动', roles: ['org_admin'], hidden: true, breadcrumb: ['活动管理', '新建活动'] }
      },
      {
        path: 'events/:id/edit',
        name: 'orgEventEdit',
        component: () => import('@/views/org/events/edit.vue'),
        meta: { title: '编辑活动', roles: ['org_admin'], hidden: true, breadcrumb: ['活动管理', '编辑活动'] }
      },
      {
        path: 'donations',
        name: 'orgDonations',
        component: () => import('@/views/org/donations/index.vue'),
        meta: { title: '捐赠项目', roles: ['org_admin'], breadcrumb: ['捐赠项目'] }
      },
      {
        path: 'donations/create',
        name: 'orgDonationCreate',
        component: () => import('@/views/org/donations/edit.vue'),
        meta: { title: '新建捐赠项目', roles: ['org_admin'], hidden: true, breadcrumb: ['捐赠项目', '新建项目'] }
      },
      {
        path: 'donations/:id/edit',
        name: 'orgDonationEdit',
        component: () => import('@/views/org/donations/edit.vue'),
        meta: { title: '编辑捐赠项目', roles: ['org_admin'], hidden: true, breadcrumb: ['捐赠项目', '编辑项目'] }
      },
      {
        path: 'animals',
        name: 'orgAnimals',
        component: () => import('@/views/org/animals/index.vue'),
        meta: { title: '宠物管理', roles: ['org_admin'], breadcrumb: ['宠物管理'] }
      },
      {
        path: 'animals/:id',
        name: 'orgAnimalDetail',
        component: () => import('@/views/org/animals/detail.vue'),
        meta: { title: '宠物详情', roles: ['org_admin'], hidden: true, breadcrumb: ['宠物管理', '宠物详情'] }
      },
      {
        path: 'checkins',
        name: 'orgCheckins',
        component: () => import('@/views/org/checkins/index.vue'),
        meta: { title: '回访管理', roles: ['org_admin'], breadcrumb: ['回访管理'] }
      }
    ]
  },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { public: true, title: '无权限' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    redirect: '/dashboard'
  }
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior() {
    return { top: 0 };
  }
});

router.onError((error, to) => {
  const message = error instanceof Error ? error.message : String(error);
  const isDynamicImportError = /Failed to fetch dynamically imported module|error loading dynamically imported module|Importing a module script failed/i.test(message);
  if (!isDynamicImportError || typeof window === 'undefined') return;

  const retryKey = 'pet-rescue-admin:dynamic-import-retry';
  const retriedPath = window.sessionStorage.getItem(retryKey);
  if (retriedPath === to.fullPath) {
    window.sessionStorage.removeItem(retryKey);
    return;
  }

  // Vite 开发服务重启或依赖重新预构建时，旧页面可能拿着失效的懒加载模块地址。
  // 这里按目标路由刷新一次，让浏览器重新获取最新的模块图，避免用户卡在当前菜单页。
  window.sessionStorage.setItem(retryKey, to.fullPath);
  window.location.assign(to.fullPath);
});

router.beforeEach((to) => {
  const authStore = useAuthStore();

  // 公开页面直接放行
  if (to.meta.public) return true;

  // 未登录 → 登录页
  if (!authStore.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } };
  }

  // 已登录但访问登录页 → 重定向到选择页
  if (to.name === 'login') {
    return { name: 'selectOrg' };
  }

  // 已登录但未选机构（且不在选择页）→ 去选择页
  if (!authStore.currentOrganizationId && to.name !== 'selectOrg') {
    return { name: 'selectOrg' };
  }

  // 已选机构但访问选择页 → 放行（允许重新选择）
  // 角色校验
  const allowRoles = to.meta.roles as string[] | undefined;
  if (allowRoles?.length && !allowRoles.some((role) => authStore.roles.includes(role))) {
    return { name: 'forbidden' };
  }

  if (to.name === 'orgStaff' && !authStore.canManageStaff) {
    return { name: 'forbidden' };
  }

  return true;
});

export default router;
