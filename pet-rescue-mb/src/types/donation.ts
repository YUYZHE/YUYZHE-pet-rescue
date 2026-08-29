import type { MyBatisPage } from './animal';

export interface DonationCampaign {
  id: number;
  organizationId: number;
  organizationName: string;
  title: string;
  description: string | null;
  contentHtml: string | null;
  coverImage: string | null;
  campaignType: number;
  campaignTypeText: string;
  startAt: string;
  endAt: string;
  targetAmount: number;
  raisedAmount: number;
  status: number;
  statusText: string;
  donatable: boolean;
}

export interface DonationRecordResult {
  id: number;
  campaignId: number;
  campaignTitle: string;
  amount: number;
  paymentMethod: string | null;
  transactionId: string | null;
  status: number | null;
  statusText: string | null;
  donateAt: string | null;
  paidAt: string | null;
  remark: string | null;
}

export type DonationCampaignPage = MyBatisPage<DonationCampaign>;
