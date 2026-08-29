import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type {
  AdoptionCheckinPageQuery,
  AdoptionCheckinRecord,
  AdoptionCheckinRemarkPayload,
  AdoptionCheckinSummaryRecord,
  AdoptionDetail,
  AdoptionPageQuery,
  AdoptionRecord,
  AdoptionStatusUpdatePayload
} from '@/types/adoption';

export const getAdoptionPageApi = (params: AdoptionPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<AdoptionRecord>>>('/org-admin/adoptions/page', params);
};

export const getAdoptionDetailApi = (id: number, organizationId: number) => {
  return request.get<unknown, ApiResponse<AdoptionDetail>>('/org-admin/adoptions/' + id, {
    params: { organizationId }
  });
};

export const updateAdoptionStatusApi = (id: number, data: AdoptionStatusUpdatePayload) => {
  return request.post<unknown, ApiResponse<AdoptionDetail>>('/org-admin/adoptions/' + id + '/status', data);
};

export const getAdoptionCheckinPageApi = (params: AdoptionCheckinPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<AdoptionCheckinRecord>>>('/org-admin/adoption-checkins/page', params);
};

export const getAdoptionCheckinSummaryPageApi = (params: AdoptionCheckinPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<AdoptionCheckinSummaryRecord>>>(
    '/org-admin/adoption-checkins/summary/page',
    params
  );
};

export const updateAdoptionCheckinRemarkApi = (id: number, data: AdoptionCheckinRemarkPayload) => {
  return request.put<unknown, ApiResponse<AdoptionCheckinRecord>>(`/org-admin/adoption-checkins/${id}/remark`, data);
};
