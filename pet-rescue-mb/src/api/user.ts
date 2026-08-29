import request from '@/utils/request';
import type { ApiResponse } from '@/types/api';
import type { UserCenterInfo, UserProfile } from '@/types/user';

export const getUserCenterInfoApi = () => {
  return request.get<unknown, ApiResponse<UserCenterInfo>>('/app/user/center');
};

export const getUserProfileApi = () => {
  return request.get<unknown, ApiResponse<UserProfile>>('/app/user/profile');
};

export const updateUserProfileApi = (data: Partial<UserProfile>) => {
  return request.put<unknown, ApiResponse<UserProfile>>('/app/user/profile', data);
};
