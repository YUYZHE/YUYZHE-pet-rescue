import request from '@/utils/request';
import type { AppEvent, AppEventPage } from '@/types/event';

export const getEventPageApi = (params: { pageNo?: number; pageSize?: number; status?: number; keyword?: string } = {}) => {
  return request.get<any, { code: number; msg: string; data: AppEventPage }>('/app/events/page', { params });
};

export const getEventDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: AppEvent }>(`/app/events/${id}`);
};

export const joinEventApi = (id: number, data: { roleName?: string; remark?: string } = {}) => {
  return request.post<any, { code: number; msg: string; data: AppEvent }>(`/app/events/${id}/join`, data);
};
