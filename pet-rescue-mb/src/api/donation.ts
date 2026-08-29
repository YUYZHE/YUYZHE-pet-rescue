import request from '@/utils/request';
import type { DonationCampaign, DonationCampaignPage, DonationRecordResult } from '@/types/donation';

export const getDonationCampaignPageApi = (
  params: { pageNo?: number; pageSize?: number; campaignType?: number; keyword?: string } = {}
) => {
  return request.get<any, { code: number; msg: string; data: DonationCampaignPage }>('/app/donation/campaigns/page', { params });
};

export const getDonationCampaignDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: DonationCampaign }>(`/app/donation/campaigns/${id}`);
};

export const donateToCampaignApi = (
  id: number,
  data: { amount: number; paymentMethod?: string; remark?: string; anonymous?: boolean }
) => {
  return request.post<any, { code: number; msg: string; data: DonationRecordResult }>(`/app/donation/campaigns/${id}/donate`, data);
};
