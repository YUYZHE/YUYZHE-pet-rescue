import request from '@/utils/request';
import type { CommunityCheckin, CommunityCheckinPage } from '@/types/community';

export const getCommunityCheckinPageApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, { code: number; msg: string; data: CommunityCheckinPage }>('/app/community/checkins/page', { params });
};

export const getCommunityCheckinDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: CommunityCheckin }>(`/app/community/checkins/${id}`);
};
