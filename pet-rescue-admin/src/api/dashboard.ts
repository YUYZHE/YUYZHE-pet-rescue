import request from '@/utils/request';
import type { ApiResponse } from '@/types/api';
import type { DashboardSummary } from '@/types/dashboard';

export const getDashboardSummaryApi = (organizationId: number) => {
  return request.get<unknown, ApiResponse<DashboardSummary>>('/org-admin/dashboard/summary', {
    params: { organizationId }
  });
};
