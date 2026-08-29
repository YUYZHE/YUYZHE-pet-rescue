import { defineStore } from 'pinia';
import type { AdminOrganization, AdminRole, AdminUser, LoginResult, TokenResult } from '@/types/auth';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: '',
    refreshToken: '',
    tokenName: 'Authorization',
    tokenPrefix: 'Bearer',
    expiresIn: 0,
    refreshExpiresIn: 0,
    userInfo: null as AdminUser | null,
    roles: [] as string[],
    permissions: [] as string[],
    organizations: [] as AdminOrganization[],
    currentOrganizationId: null as number | null
  }),

  getters: {
    isLoggedIn: (state) => Boolean(state.accessToken),
    currentOrganization: (state): AdminOrganization | null =>
      state.organizations.find((item) => item.id === state.currentOrganizationId) || null,
    currentOrganizationRoleType(): string | null {
      return this.currentOrganization?.roleType || null;
    },
    canManageStaff(): boolean {
      return ['owner', 'admin'].includes(this.currentOrganizationRoleType || '');
    },
    defaultWorkspace: (state): AdminRole | null => {
      if (state.roles.includes('org_admin')) return 'org_admin';
      return null;
    },
    hasRole: (state) => (role: AdminRole) => state.roles.includes(role)
  },

  actions: {
    setLoginInfo(data: LoginResult) {
      this.setTokenInfo(data);
      this.userInfo = data.user;
      this.roles = data.roles || [];
      this.permissions = data.permissions || [];
      this.organizations = data.organizations || [];
      // 不在此处自动选中机构，交给用户在选择页决定
    },

    /** 用户在工作台选择/切换机构后调用 */
    setCurrentOrg(orgId: number) {
      this.currentOrganizationId = orgId;
    },

    setTokenInfo(data: TokenResult) {
      this.accessToken = data.accessToken;
      this.refreshToken = data.refreshToken;
      this.tokenName = data.tokenName || 'Authorization';
      this.tokenPrefix = data.tokenPrefix || 'Bearer';
      this.expiresIn = data.expiresIn;
      this.refreshExpiresIn = data.refreshExpiresIn;
    },

    patchUserInfo(data: Partial<AdminUser>) {
      if (!this.userInfo) return;
      this.userInfo = { ...this.userInfo, ...data };
    },

    logout() {
      this.$reset();
    }
  },

  persist: true
});
