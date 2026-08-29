interface PageQuery {
  pageNo?: number;
  pageSize?: number;
}

export interface OrgDonationCampaign {
  id: number;
  organizationId: number;
  organizationName: string | null;
  title: string;
  description: string | null;
  contentHtml: string | null;
  coverImage: string | null;
  coverImageObjectName: string | null;
  campaignType: number;
  campaignTypeText: string;
  targetAmount: number;
  raisedAmount: number;
  status: number;
  statusText: string;
  startAt: string | null;
  endAt: string | null;
  recordCount: number;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface OrgDonationCampaignPageQuery extends PageQuery {
  organizationId?: number;
  status?: number;
  campaignType?: number;
  keyword?: string;
}

export interface OrgDonationCampaignSavePayload {
  organizationId: number;
  title: string;
  description?: string;
  contentHtml?: string;
  coverImage?: string;
  campaignType?: number;
  targetAmount?: number;
  startAt?: string;
  endAt?: string;
  status?: number;
}

export interface OrgDonationRecord {
  id: number;
  campaignId: number;
  campaignTitle: string;
  userId: number;
  username: string;
  amount: number;
  paymentMethod: string;
  transactionId: string;
  status: number;
  statusText: string;
  donateAt: string | null;
  paidAt: string | null;
  anonymous: boolean;
  remark: string | null;
}

export interface OrgDonationRecordPageQuery extends PageQuery {
  organizationId?: number;
}
