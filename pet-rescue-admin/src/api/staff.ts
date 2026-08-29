import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type { OrgStaff, OrgStaffCreatePayload, OrgStaffPageQuery, OrgStaffUpdatePayload } from '@/types/staff';

export const getOrgStaffPageApi = (data: OrgStaffPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgStaff>>>('/org-admin/staff/page', data);
};

export const createOrgStaffApi = (data: OrgStaffCreatePayload) => {
  return request.post<unknown, ApiResponse<OrgStaff>>('/org-admin/staff', data);
};

export const updateOrgStaffApi = (id: number, data: OrgStaffUpdatePayload) => {
  return request.put<unknown, ApiResponse<OrgStaff>>(`/org-admin/staff/${id}`, data);
};
