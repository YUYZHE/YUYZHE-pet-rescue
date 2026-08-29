import request from '@/utils/request';
import { useAuthStore } from '@/stores/auth';
import type { ApiResponse } from '@/types/api';
import type { OrganizationProfile, OrganizationUpdatePayload } from '@/types/organization';

export const getOrganizationProfileApi = () => {
  return request.get<unknown, ApiResponse<OrganizationProfile>>('/org-admin/organization/profile', {
    params: { organizationId: useCurrentOrganizationId() }
  });
};

export const updateOrganizationApi = (data: OrganizationUpdatePayload) => {
  return request.put<unknown, ApiResponse<OrganizationProfile>>('/org-admin/organization/profile', data, {
    params: { organizationId: useCurrentOrganizationId() }
  });
};

function useCurrentOrganizationId() {
  return useAuthStore().currentOrganizationId || undefined;
}
