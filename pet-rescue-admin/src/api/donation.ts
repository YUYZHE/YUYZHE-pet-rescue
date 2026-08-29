import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type {
  OrgDonationCampaign,
  OrgDonationCampaignPageQuery,
  OrgDonationCampaignSavePayload,
  OrgDonationRecord,
  OrgDonationRecordPageQuery
} from '@/types/donation';

export const getOrgDonationCampaignPageApi = (data: OrgDonationCampaignPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgDonationCampaign>>>('/org-admin/donation/campaigns/page', data);
};

export const getOrgDonationCampaignDetailApi = (id: number, organizationId: number) => {
  return request.get<unknown, ApiResponse<OrgDonationCampaign>>(`/org-admin/donation/campaigns/${id}`, {
    params: { organizationId }
  });
};

export const createOrgDonationCampaignApi = (data: OrgDonationCampaignSavePayload) => {
  return request.post<unknown, ApiResponse<OrgDonationCampaign>>('/org-admin/donation/campaigns', data);
};

export const updateOrgDonationCampaignApi = (id: number, data: OrgDonationCampaignSavePayload) => {
  return request.put<unknown, ApiResponse<OrgDonationCampaign>>(`/org-admin/donation/campaigns/${id}`, data);
};

export const updateOrgDonationCampaignStatusApi = (id: number, data: { organizationId: number; status: number }) => {
  return request.post<unknown, ApiResponse<OrgDonationCampaign>>(`/org-admin/donation/campaigns/${id}/status`, data);
};

export const getOrgDonationRecordPageApi = (campaignId: number, data: OrgDonationRecordPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgDonationRecord>>>(
    `/org-admin/donation/campaigns/${campaignId}/records/page`,
    data
  );
};
