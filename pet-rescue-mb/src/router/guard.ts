import type { Router } from 'vue-router';
import { useUserStore } from '../stores/user';

export function setupRouterGuard(router: Router) {
  router.beforeEach(async (to, from) => {
    const userStore = useUserStore();
    
    // 1. 判断是否需要登录权限
    // 假设除了 login 页面，其他都需要登录（或者根据 meta.requiresAuth 判断）
    const requiresAuth = to.matched.some(record => record.meta.requiresAuth);
    
    if (requiresAuth && !userStore.isLoggedIn) {
      // 未登录，跳转登录页
      return { name: 'login', query: { redirect: to.fullPath } };
    } else if (to.name === 'login' && userStore.isLoggedIn) {
      // 已登录但访问登录页，直接跳转首页
      return { path: '/' };
    } else {
      // 2. 判断按钮/页面级权限
      const requiredPermissions = to.meta.permissions as string[];
      if (requiredPermissions && requiredPermissions.length > 0) {
        const hasPerm = requiredPermissions.every(perm => userStore.hasPermission(perm));
        if (!hasPerm) {
          // 无权限，跳转 403 页面或提示
          console.warn('无权限访问:', to.fullPath);
          return { path: '/403' }; // 假设有 403 页面
        }
      }
      return true;
    }
  });
}
