import { defineStore } from 'pinia';
import type { LoginResult, TokenResult, UserInfo } from '../types/user';

export const useUserStore = defineStore('user', {
  state: () => ({
    accessToken: '' as string,
    refreshToken: '' as string,
    tokenName: 'Authorization' as string,
    tokenPrefix: 'Bearer' as string,
    expiresIn: 0 as number,
    refreshExpiresIn: 0 as number,
    userInfo: null as UserInfo | null,
    roles: [] as string[],
    permissions: [] as string[]
  }),

  getters: {
    isLoggedIn: (state) => !!state.accessToken,
    token: (state) => state.accessToken,
    hasPermission: (state) => (permissionCode: string) => {
      return state.permissions.includes(permissionCode);
    }
  },

  actions: {
    setLoginInfo(data: LoginResult) {
      this.setTokenInfo(data);
      this.userInfo = data.user;
      this.roles = data.roles;
      this.permissions = data.permissions;
    },

    setAccountSnapshot(data: Pick<LoginResult, 'user' | 'roles' | 'permissions'>) {
      this.userInfo = data.user;
      this.roles = data.roles || [];
      this.permissions = data.permissions || [];
    },

    setTokenInfo(data: TokenResult) {
      this.accessToken = data.accessToken;
      this.refreshToken = data.refreshToken;
      this.tokenName = data.tokenName || 'Authorization';
      this.tokenPrefix = data.tokenPrefix || 'Bearer';
      this.expiresIn = data.expiresIn;
      this.refreshExpiresIn = data.refreshExpiresIn;
    },

    patchUserInfo(data: Partial<UserInfo>) {
      if (!this.userInfo) return;
      this.userInfo = {
        ...this.userInfo,
        ...data
      };
    },

    logout() {
      this.accessToken = '';
      this.refreshToken = '';
      this.tokenName = 'Authorization';
      this.tokenPrefix = 'Bearer';
      this.expiresIn = 0;
      this.refreshExpiresIn = 0;
      this.userInfo = null;
      this.roles = [];
      this.permissions = [];
      localStorage.removeItem('user');
    }
  },

  persist: true
});
