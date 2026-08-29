export enum UserStatus {
  DISABLED = 0,
  ACTIVE = 1,
  LOCKED = 2
}

export type LoginAccountType = 'phone' | 'email';

export type AuthMode = 'code' | 'password';

export interface UserInfo {
  id: number;
  username: string;
  phone: string | null;
  phoneVerified?: number | null;
  email: string | null;
  emailVerified?: number | null;
  passwordSet?: number | null;
  status: UserStatus;
  registeredFrom?: string | null;
  agreementVersion?: string | null;
  lastLoginAt: string | null;
  createdAt: string | null;
  profileCompleted: boolean;
  newUser: boolean;
}

export interface RoleInfo {
  id: number;
  code: string;
  name: string;
}

export interface PermissionInfo {
  id: number;
  code: string;
  name: string;
}

export interface LoginResult {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  expiresIn: number;
  refreshExpiresIn: number;
  user: UserInfo;
  roles: string[];
  permissions: string[];
}

export interface TokenResult {
  accessToken: string;
  refreshToken: string;
  tokenName: string;
  tokenPrefix: string;
  expiresIn: number;
  refreshExpiresIn: number;
}

export interface SendCodeResult {
  expiresIn: number;
  resendAfter: number;
  debugCode?: string;
}

export interface UserCenterStats {
  volunteerHours: number;
  donationAmount: number;
  eventCount: number;
  favoriteCount: number;
}

export interface UserCenterInfo {
  avatar: string | null;
  nickname: string;
  isVerified: boolean;
  isVolunteer: boolean;
  stats: UserCenterStats;
}

export interface UserProfile {
  id: number;
  userId: number;
  avatar: string | null;
  avatarObjectName: string | null;
  nickname: string | null;
  realName: string | null;
  gender: string | null;
  birthDate: string | null;
  occupation: string | null;
  province: string | null;
  city: string | null;
  address: string | null;
  preferredSpecies: string | null;
  preferredSize: string | null;
  activityLevel: number | null;
  petExperienceLevel: number | null;
  housingType: number | null;
  careTimeLevel: number | null;
  homeSize: string | null;
  petExperience: string | null;
  dailyActivity: string | null;
  hasChildren: number | boolean;
  hasElderly: number | boolean;
  hobbies: string | null;
}

