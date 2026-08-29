export interface TokenResult {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  expiresIn: number;
  refreshExpiresIn: number;
}

export interface LoginResult extends TokenResult {
  user: {
    id: number;
    username: string;
    nickname?: string;
    avatar?: string;
  };
  roles: string[];
  permissions: string[];
}

export interface LoginReq {
  accountType: 'phone' | 'email';
  account: string;
  countryCode?: string;
  password: string;
  encrypted: boolean;
  clientType: string;
  deviceId: string;
  deviceName: string;
}
