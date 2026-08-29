import request from '@/utils/request';
import type { ApiResponse } from '@/types/api';
import type { LoginResult, PasswordLoginPayload, TokenResult } from '@/types/auth';

export const loginByOrgPasswordApi = (data: PasswordLoginPayload) => {
  return request.post<unknown, ApiResponse<LoginResult>>('/org-admin/auth/login', data);
};

export const refreshTokenApi = (refreshToken: string) => {
  return request.post<unknown, ApiResponse<TokenResult>>('/org-admin/auth/token/refresh', {
    refreshToken,
    clientType: 'WEB_ADMIN'
  });
};

export const getCurrentUserApi = () => {
  return request.get<unknown, ApiResponse<LoginResult>>('/org-admin/auth/me');
};

export const logoutApi = (refreshToken?: string) => {
  return request.post<unknown, ApiResponse<null>>('/org-admin/auth/logout', {
    refreshToken
  });
};

export const getPublicKeyApi = () => {
  return request.get<unknown, ApiResponse<string>>('/org-admin/auth/public-key');
};
