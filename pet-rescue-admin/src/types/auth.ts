export type AdminRole = 'org_admin';

export interface AdminUser {
  id: number;
  username?: string;
  phone?: string;
  email?: string;
  status?: number;
  profileCompleted?: boolean;
}

export interface AdminOrganization {
  id: number;
  name: string;
  type?: string;
  province?: string;
  city?: string;
  status?: number;
  roleType?: 'owner' | 'admin' | 'staff';
  roleTypeText?: string;
}

export interface LoginResult {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  expiresIn: number;
  refreshExpiresIn: number;
  user: AdminUser;
  roles: string[];
  permissions: string[];
  organizations?: AdminOrganization[];
  currentOrganizationId?: number;
}

export interface TokenResult {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  expiresIn: number;
  refreshExpiresIn: number;
}

export interface PasswordLoginPayload {
  accountType: 'phone' | 'email';
  account: string;
  countryCode?: string;
  password: string;
  encrypted?: boolean;
  captchaVerifyParam: string;
  clientType: 'WEB_ADMIN';
}
