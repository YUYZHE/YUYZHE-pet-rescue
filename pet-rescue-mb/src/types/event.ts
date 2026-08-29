import type { MyBatisPage } from './animal';

export interface AppEvent {
  id: number;
  organizationId: number;
  organizationName: string;
  title: string;
  description: string | null;
  contentHtml: string | null;
  coverImage: string | null;
  location: string | null;
  eventType: number;
  eventTypeText: string;
  startAt: string;
  endAt: string;
  volunteersNeeded: number;
  donationGoal: number;
  status: number;
  statusText: string;
  participantCount: number;
  joined: boolean;
  participantStatus: number | null;
  participantStatusText: string | null;
  canJoin: boolean | null;
  joinTip: string | null;
}

export type AppEventPage = MyBatisPage<AppEvent>;
