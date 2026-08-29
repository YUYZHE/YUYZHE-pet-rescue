import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { ElMessage } from 'element-plus';
import router from '@/router';
import { useAuthStore } from '@/stores/auth';
import type { ApiResponse } from '@/types/api';
import type { TokenResult } from '@/types/auth';

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json'
  }
});

let refreshing: Promise<string | null> | null = null;

function attachToken(config: InternalAxiosRequestConfig) {
  const authStore = useAuthStore();
  if (authStore.accessToken) {
    config.headers[authStore.tokenName || 'Authorization'] = `${authStore.tokenPrefix || 'Bearer'} ${authStore.accessToken}`;
  }
  return config;
}

async function refreshAccessToken() {
  const authStore = useAuthStore();
  if (!authStore.refreshToken) return null;

  if (!refreshing) {
    refreshing = axios.post<ApiResponse<TokenResult>>('/org-admin/auth/token/refresh', {
      refreshToken: authStore.refreshToken,
      clientType: 'WEB_ADMIN'
    }, {
      baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
      timeout: 12000
    }).then((response) => {
      if (response.data.code !== 0) {
        throw new Error(response.data.msg || '刷新登录状态失败');
      }
      authStore.setTokenInfo(response.data.data);
      return response.data.data.accessToken;
    }).catch(() => {
      authStore.logout();
      return null;
    }).finally(() => {
      refreshing = null;
    });
  }
  return refreshing;
}

service.interceptors.request.use(
  (config) => attachToken(config),
  (error) => Promise.reject(error)
);

service.interceptors.response.use(
  async (response) => {
    const body = response.data as ApiResponse<unknown>;
    if (body.code === 0) return body as unknown as typeof response;

    if (body.code === 401) {
      const originalRequest = response.config as InternalAxiosRequestConfig & { _retry?: boolean };
      if (!originalRequest._retry) {
        originalRequest._retry = true;
        const newToken = await refreshAccessToken();
        if (newToken) return service(originalRequest);
      }
      useAuthStore().logout();
      await router.replace({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } });
      return Promise.reject(new Error(body.msg || '登录已过期'));
    }

    ElMessage.error(body.msg || '请求处理失败');
    return Promise.reject(new Error(body.msg || '请求处理失败'));
  },
  async (error: AxiosError) => {
    const originalRequest = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;

    if (error.response?.status === 401 && originalRequest && !originalRequest._retry) {
      originalRequest._retry = true;
      const newToken = await refreshAccessToken();
      if (newToken) return service(originalRequest);
    }

    if (error.response?.status === 401) {
      const authStore = useAuthStore();
      authStore.logout();
      await router.replace({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } });
      return Promise.reject(error);
    }

    ElMessage.error(error.message || '网络请求失败');
    return Promise.reject(error);
  }
);

export default service;
