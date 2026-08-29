import axios from 'axios';
import type { AxiosError, AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from 'axios';
import { useUserStore } from '@/stores/user';
import { useToast } from '../composables/useToast';
import type { ApiResponse } from '@/types/api';
import type { TokenResult } from '@/types/user';

const { showToast } = useToast();

// 创建 Axios 实例
const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api', // API 基础路径
  timeout: 10000, // 请求超时时间 (10秒)
  headers: {
    'Content-Type': 'application/json'
  }
});

// 记录当前是否正在刷新 Token 的 Promise，用于防止并发请求时触发多次刷新
let refreshing: Promise<string | null> | null = null;

/**
 * 将 Token 附加到请求头中
 * @param config 请求配置对象
 * @returns 修改后的请求配置对象
 */
function attachToken(config: InternalAxiosRequestConfig) {
  const userStore = useUserStore();
  if (userStore.accessToken) {
    const tokenName = userStore.tokenName || 'Authorization';
    const tokenPrefix = userStore.tokenPrefix || 'Bearer';
    // 按照规范拼接请求头，例如: Authorization: Bearer <token>
    config.headers[tokenName] = `${tokenPrefix} ${userStore.accessToken}`;
  }
  return config;
}

/**
 * 刷新 Access Token 的核心逻辑
 * @returns 刷新成功返回新的 Access Token，失败返回 null
 */
async function refreshAccessToken() {
  const userStore = useUserStore();
  // 如果没有 Refresh Token，则直接返回 null，无法刷新
  if (!userStore.refreshToken) {
    return null;
  }

  // 如果当前没有正在刷新的请求，则发起一个新的刷新请求
  if (!refreshing) {
    refreshing = axios.post<ApiResponse<TokenResult>>(
      '/app/auth/token/refresh',
      { refreshToken: userStore.refreshToken, clientType: 'APP' },
      {
        baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
        timeout: 10000,
        headers: { 'Content-Type': 'application/json' }
      }
    ).then((response) => {
      // 业务约定 code !== 0 表示刷新失败
      if (response.data.code !== 0) {
        throw new Error(response.data.msg || '刷新登录状态失败');
      }
      // 刷新成功，更新全局 Store 中的 Token 信息
      userStore.setTokenInfo(response.data.data);
      return response.data.data.accessToken;
    }).catch(() => {
      // 刷新异常（比如 Refresh Token 也过期了），执行登出逻辑
      userStore.logout();
      return null;
    }).finally(() => {
      // 请求结束，重置 refreshing 状态
      refreshing = null;
    });
  }

  // 返回刷新 Promise，并发的其他请求会在此处等待，直到刷新完成
  return refreshing;
}

// 请求拦截器：在发送请求前统一附加 Access Token
service.interceptors.request.use(
  (config) => attachToken(config),
  (error) => Promise.reject(error)
);

// 响应拦截器：处理接口返回的业务状态码以及特殊状态（如无感刷新）
service.interceptors.response.use(
  async (response: AxiosResponse) => {
    const res = response.data;
    const code = res.code;
    const msg = res.msg || res.message || '未知错误';

    // 业务正常，直接返回数据
    if (code === 0) {
      return res;
    }

    // 处理业务层面返回的 401 状态（Token 过期）
    if (code === 401) {
      const originalRequest = response.config as InternalAxiosRequestConfig & { _retry?: boolean };
      // 检查该请求是否已经重试过，防止死循环
      if (!originalRequest._retry) {
        originalRequest._retry = true;
        const newToken = await refreshAccessToken(); // 尝试无感刷新 Token
        if (newToken) {
          // 获取到新 Token 后，重新发出之前因为过期待处理的请求
          // （因为原请求配置会被再次传给 service 执行）
          return service(originalRequest);
        }
      }
      
      showToast({ message: '登录已过期，请重新登录', type: 'error' });
      const userStore = useUserStore();
      userStore.logout();
      if (!window.location.pathname.includes('/login')) {
        window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`;
      }
      return Promise.reject(Object.assign(new Error(msg), { response, businessCode: 401 }));
    }

    // 其他业务错误统一处理
    switch (code) {
      case 403:
        showToast({ message: '您没有操作权限', type: 'error' });
        break;
      case 500:
        showToast({ message: '服务器繁忙，请稍后再试', type: 'error' });
        break;
      default:
        showToast({ message: msg, type: 'error' });
    }

    return Promise.reject(new Error(msg));
  },
  async (error: AxiosError) => {
    const userStore = useUserStore();
    const originalRequest = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const status = error.response?.status;
    const businessCode = (error as unknown as { businessCode?: number }).businessCode;

    // 处理 HTTP 状态码为 401 或者是拦截器业务抛出的 401，尝试无感刷新
    if ((status === 401 || businessCode === 401) && originalRequest && !originalRequest._retry) {
      originalRequest._retry = true;
      const newToken = await refreshAccessToken();
      if (newToken) {
        return service(originalRequest);
      }
    }

    // 若无感刷新失败，或当前本身就是彻底失效，引导重新登录
    if (status === 401 || businessCode === 401) {
      showToast({ message: '登录已过期，请重新登录', type: 'error' });
      userStore.logout();
      // 如果当前不是登录页，则跳转至登录页并携带重定向参数
      if (!window.location.pathname.includes('/login')) {
        window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`;
      }
      return Promise.reject(error);
    }

    // 处理其他常见的 HTTP 网络请求错误
    let message = '网络请求失败';
    if (error.response) {
      switch (error.response.status) {
        case 404:
          message = '请求资源不存在';
          break;
        case 500:
          message = '服务器内部错误';
          break;
        case 502:
          message = '网关错误';
          break;
        case 504:
          message = '网络超时';
          break;
        default:
          message = (error.response.data as { msg?: string; message?: string })?.msg
            || (error.response.data as { msg?: string; message?: string })?.message
            || '服务器响应异常';
      }
    } else if (error.message.includes('timeout')) {
      message = '请求超时，请检查网络';
    }

    showToast({ message, type: 'error' });
    return Promise.reject(error);
  }
);

export default service;
