import request from '@/utils/request';
import type { AdoptionActiveResult, AdoptionApplyResult, AdoptionDetail } from '@/types/my';

export const getMyDonationRecordsApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, any>('/app/user/donations/page', { params });
};

export const getMyEventRecordsApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, any>('/app/user/events/page', { params });
};

export const getMyVolunteerCenterApi = () => {
  return request.get<any, any>('/app/user/volunteer/center');
};

export const getVolunteerOrganizationsApi = (params: { city?: string; latitude?: number; longitude?: number } = {}) => {
  return request.get<any, any>('/app/user/volunteer/organizations', { params });
};

export const applyVolunteerApi = (data: { organizationId: number; reason: string }) => {
  return request.post<any, any>('/app/user/volunteer/apply', data);
};

export const getMyAdoptionRecordsApi = (params: { pageNo?: number; pageSize?: number; tab?: string } = {}) => {
  return request.get<any, any>('/app/user/adoptions/page', { params });
};

export const getMyAdoptionDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: AdoptionDetail }>(`/app/user/adoptions/${id}`);
};

export const cancelMyAdoptionApi = (id: number) => {
  return request.post<any, { code: number; msg: string; data: AdoptionDetail }>(`/app/user/adoptions/${id}/cancel`);
};

export const createMyAdoptionCheckinApi = (
  id: number,
  data: { contentText?: string; photoUrl?: string; photoUrls?: string[]; videoUrl?: string; videoUrls?: string[]; rating?: number | null }
) => {
  return request.post<any, { code: number; msg: string; data: AdoptionDetail }>(`/app/user/adoptions/${id}/checkins`, data);
};

export const signMyAdoptionAgreementApi = (id: number, data: { signature: string }) => {
  return request.post<any, { code: number; msg: string; data: AdoptionDetail }>(
    `/app/user/adoptions/${id}/agreement/sign`,
    data
  );
};

export const getActiveAdoptionByAnimalApi = (animalId: number) => {
  return request.get<any, { code: number; msg: string; data: AdoptionActiveResult }>('/app/user/adoptions/active', {
    params: { animalId }
  });
};

export const applyAdoptionApi = (data: { animalId: number; applyNote?: string }) => {
  return request.post<any, { code: number; msg: string; data: AdoptionApplyResult }>('/app/user/adoptions/apply', data);
};
