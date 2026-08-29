import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

declare module 'vue-router' {
  interface RouteMeta {
    title?: string;
    public?: boolean;
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/index.vue'),
    meta: { public: true, title: '平台登录' }
  },
  {
    path: '/',
    component: () => import('@/layouts/PlatformLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/users/index.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'organizations',
        name: 'organizations',
        component: () => import('@/views/organizations/index.vue'),
        meta: { title: '机构管理' }
      },
      {
        path: 'organization-applications',
        name: 'organization-applications',
        component: () => import('@/views/organization-applications/index.vue'),
        meta: { title: '入驻审核' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
});

router.beforeEach((to) => {
  const authStore = useAuthStore();
  if (to.meta.public) return true;
  if (!authStore.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } };
  }
  if (!authStore.isPlatformAdmin) {
    authStore.logout();
    return { name: 'login' };
  }
  return true;
});

export default router;
