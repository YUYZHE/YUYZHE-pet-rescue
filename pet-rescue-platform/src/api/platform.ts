import request from '@/utils/request';
import type { PageResult } from '@/types/api';
import type {
  OrganizationApplication,
  PlatformDashboardSummary,
  PlatformOrganization,
  PlatformUser
} from '@/types/platform';

export interface PageReq {
  pageNo: number;
  pageSize: number;
  keyword?: string;
  status?: number;
  roleCode?: string;
}

export function pageUsers(data: PageReq) {
  return request.post<unknown, { data: PageResult<PlatformUser> }>('/platform-admin/users/page', data);
}

export function getDashboardSummary() {
  return request.get<unknown, { data: PlatformDashboardSummary }>('/platform-admin/dashboard/summary');
}

export function updateUserStatus(id: number, status: number) {
  return request.put<unknown, { data: PlatformUser }>(`/platform-admin/users/${id}/status`, { status });
}

export function updateUserRoles(id: number, roleCodes: string[]) {
  return request.put<unknown, { data: PlatformUser }>(`/platform-admin/users/${id}/roles`, { roleCodes });
}

export function pageOrganizations(data: PageReq) {
  return request.post<unknown, { data: PageResult<PlatformOrganization> }>('/platform-admin/organizations/page', data);
}

export function updateOrganizationStatus(id: number, status: number) {
  return request.put<unknown, { data: PlatformOrganization }>(`/platform-admin/organizations/${id}/status`, { status });
}

export function updateOrganization(id: number, data: Partial<PlatformOrganization>) {
  return request.put<unknown, { data: PlatformOrganization }>(`/platform-admin/organizations/${id}`, data);
}

export function pageOrganizationApplications(data: PageReq) {
  return request.post<unknown, { data: PageResult<OrganizationApplication> }>(
    '/platform-admin/organization-applications/page',
    data
  );
}

export function reviewOrganizationApplication(id: number, data: { status: number; reviewRemark?: string; targetOrganizationId?: number }) {
  return request.put<unknown, { data: OrganizationApplication }>(
    `/platform-admin/organization-applications/${id}/review`,
    data
  );
}
