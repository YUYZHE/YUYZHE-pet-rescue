import request from '@/utils/request';
import type { LoginReq, LoginResult } from '@/types/auth';

export function loginByPassword(data: LoginReq) {
  return request.post<unknown, { data: LoginResult }>('/platform-admin/auth/login', data);
}

export function loadMe() {
  return request.get<unknown, { data: LoginResult }>('/platform-admin/auth/me');
}

export function logout(refreshToken?: string) {
  return request.post('/platform-admin/auth/logout', { refreshToken });
}
