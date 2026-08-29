import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type {
  VolunteerApplicationPageQuery,
  VolunteerApplicationRecord,
  VolunteerAuditPayload,
  VolunteerMember,
  VolunteerMemberPageQuery,
  VolunteerUpdatePayload
} from '@/types/volunteer';

export const getVolunteerApplicationPageApi = (params: VolunteerApplicationPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<VolunteerApplicationRecord>>>(
    '/org-admin/volunteers/applications/page',
    params
  );
};

export const auditVolunteerApplicationApi = (id: number, data: VolunteerAuditPayload) => {
  return request.post<unknown, ApiResponse<VolunteerApplicationRecord>>(
    `/org-admin/volunteers/applications/${id}/audit`,
    data
  );
};

export const getVolunteerMemberPageApi = (params: VolunteerMemberPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<VolunteerMember>>>(
    '/org-admin/volunteers/members/page',
    params
  );
};

export const updateVolunteerMemberApi = (id: number, data: VolunteerUpdatePayload) => {
  return request.put<unknown, ApiResponse<VolunteerMember>>(`/org-admin/volunteers/members/${id}`, data);
};
