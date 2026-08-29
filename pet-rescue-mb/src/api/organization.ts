import request from '@/utils/request';
import type { AppOrganizationDetail } from '@/types/animal';
import type {
  OrganizationApplication,
  OrganizationApplicationCreatePayload,
  OrganizationApplicationPage
} from '@/types/organization';

export const getOrganizationDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: AppOrganizationDetail }>(`/app/organizations/${id}`);
};

export const createOrganizationApplicationApi = (data: OrganizationApplicationCreatePayload) => {
  return request.post<any, { code: number; msg: string; data: OrganizationApplication }>('/app/organization-applications', data);
};

export const getMyOrganizationApplicationPageApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, { code: number; msg: string; data: OrganizationApplicationPage }>(
    '/app/organization-applications/page',
    { params }
  );
};

export const getMyOrganizationApplicationDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: OrganizationApplication }>(
    `/app/organization-applications/${id}`
  );
};
