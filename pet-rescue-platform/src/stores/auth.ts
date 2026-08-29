import { defineStore } from 'pinia';
import type { LoginResult, TokenResult } from '@/types/auth';

interface AuthState {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  roles: string[];
  permissions: string[];
  user: LoginResult['user'] | null;
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    accessToken: '',
    refreshToken: '',
    tokenName: 'Authorization',
    tokenPrefix: 'Bearer',
    roles: [],
    permissions: [],
    user: null
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.accessToken),
    isPlatformAdmin: (state) => state.roles.includes('platform_admin')
  },
  actions: {
    setLoginResult(result: LoginResult) {
      this.setTokenInfo(result);
      this.roles = result.roles || [];
      this.permissions = result.permissions || [];
      this.user = result.user;
    },
    setTokenInfo(result: TokenResult) {
      this.accessToken = result.accessToken;
      this.refreshToken = result.refreshToken;
      this.tokenName = result.tokenName || 'Authorization';
      this.tokenPrefix = result.tokenPrefix || 'Bearer';
    },
    logout() {
      this.accessToken = '';
      this.refreshToken = '';
      this.tokenName = 'Authorization';
      this.tokenPrefix = 'Bearer';
      this.roles = [];
      this.permissions = [];
      this.user = null;
    }
  },
  persist: true
});
