import request from '../utils/request';
import type { ApiResponse } from '@/types/api';
import type { LoginAccountType, LoginResult, SendCodeResult, TokenResult } from '@/types/user';

export interface SendCodePayload {
  accountType: LoginAccountType;
  account: string;
  countryCode?: string;
  scene: 'login' | 'bind' | 'password' | 'reset_password';
  captchaVerifyParam?: string;
}

export interface CodeLoginPayload {
  accountType: LoginAccountType;
  account: string;
  countryCode?: string;
  code: string;
  agreementAccepted: boolean;
  agreementVersion?: string;
  deviceId?: string;
  deviceName?: string;
  clientType?: string;
}

export interface PasswordLoginPayload {
  accountType: LoginAccountType;
  account: string;
  countryCode?: string;
  password: string;
  captchaVerifyParam: string;
  encrypted?: boolean;
  deviceId?: string;
  deviceName?: string;
  clientType?: string;
}

export interface BindAccountPayload {
  accountType: LoginAccountType;
  account: string;
  countryCode?: string;
  code: string;
}

export interface ChangePasswordPayload {
  oldPassword?: string;
  newPassword: string;
  encrypted?: boolean;
  verificationAccountType?: LoginAccountType;
  verificationAccount?: string;
  countryCode?: string;
  code?: string;
  captchaVerifyParam: string;
}

export interface ResetPasswordPayload {
  accountType: LoginAccountType;
  account: string;
  countryCode?: string;
  code: string;
  newPassword: string;
  captchaVerifyParam: string;
  encrypted?: boolean;
}

export const sendCodeApi = (data: SendCodePayload) => {
  return request.post<unknown, ApiResponse<SendCodeResult>>('/app/auth/code/send', data);
};

export const loginByCodeApi = (data: CodeLoginPayload) => {
  return request.post<unknown, ApiResponse<LoginResult>>('/app/auth/login/code', data);
};

export const loginByPasswordApi = (data: PasswordLoginPayload) => {
  return request.post<unknown, ApiResponse<LoginResult>>('/app/auth/login/password', data);
};

export const refreshTokenApi = (refreshToken: string) => {
  return request.post<unknown, ApiResponse<TokenResult>>('/app/auth/token/refresh', {
    refreshToken,
    clientType: 'APP'
  });
};

export const logoutApi = (refreshToken?: string) => {
  return request.post<unknown, ApiResponse<null>>('/app/auth/logout', { refreshToken });
};

export const getPublicKeyApi = () => {
  return request.get<unknown, ApiResponse<string>>('/app/auth/public-key');
};

export const getUserInfoApi = () => {
  return request.get<unknown, ApiResponse<LoginResult>>('/app/auth/me');
};

export const bindAccountApi = (data: BindAccountPayload) => {
  return request.post<unknown, ApiResponse<LoginResult>>('/app/auth/account/bind', data);
};

export const changePasswordApi = (data: ChangePasswordPayload) => {
  return request.post<unknown, ApiResponse<LoginResult>>('/app/auth/password/change', data);
};

export const resetPasswordApi = (data: ResetPasswordPayload) => {
  return request.post<unknown, ApiResponse<null>>('/app/auth/password/reset', data);
};
