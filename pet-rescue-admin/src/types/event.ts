interface PageQuery {
  pageNo?: number;
  pageSize?: number;
}

export interface OrgEvent {
  id: number;
  organizationId: number;
  title: string;
  description: string | null;
  contentHtml: string | null;
  coverImage: string | null;
  coverImageObjectName: string | null;
  location: string | null;
  eventType: number;
  eventTypeText: string;
  startAt: string;
  endAt: string;
  volunteersNeeded: number;
  donationGoal: number;
  status: number;
  statusText: string;
  appliedCount: number;
  approvedCount: number;
  attendedCount: number;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface OrgEventPageQuery extends PageQuery {
  organizationId?: number;
  status?: number;
  eventType?: number;
  keyword?: string;
}

export interface OrgEventSavePayload {
  organizationId: number;
  title: string;
  description?: string;
  contentHtml?: string;
  coverImage?: string;
  location?: string;
  eventType?: number;
  startAt: string;
  endAt: string;
  volunteersNeeded?: number;
  donationGoal?: number;
  status?: number;
}

export interface OrgEventParticipant {
  id: number;
  eventId: number;
  eventTitle: string;
  userId: number;
  username: string;
  phone: string | null;
  roleName: string | null;
  status: number;
  statusText: string;
  joinedAt: string | null;
  remark: string | null;
}

export interface OrgEventParticipantPageQuery extends PageQuery {
  organizationId?: number;
  status?: number;
  keyword?: string;
}
