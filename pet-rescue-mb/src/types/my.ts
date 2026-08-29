import type { MyBatisPage } from './animal';

export interface DonationRecord {
  id: number;
  campaignId: number;
  campaignTitle: string;
  amount: number;
  paymentMethod: string | null;
  transactionId: string | null;
  status: number | null;
  statusText: string | null;
  donateAt: string;
  paidAt: string | null;
  remark: string | null;
}

export interface EventRecord {
  id: number;
  eventId: number;
  title: string | null;
  location: string | null;
  eventType: number | null;
  eventTypeText: string | null;
  roleName: string | null;
  participantStatus: number;
  participantStatusText: string;
  eventStatus: number | null;
  startAt: string | null;
  endAt: string | null;
  joinedAt: string | null;
}

export interface VolunteerMembership {
  id: number;
  organizationId: number;
  organizationName: string;
  roleName: string | null;
  status: number;
  statusText: string;
  totalHours: number;
  joinedAt: string | null;
}

export interface VolunteerApplication {
  id: number;
  organizationId: number;
  organizationName: string;
  reason: string | null;
  status: number;
  statusText: string;
  applyAt: string | null;
  updatedAt: string | null;
}

export interface VolunteerCenter {
  isVolunteer: boolean;
  totalHours: number;
  memberships: VolunteerMembership[];
  applications: VolunteerApplication[];
}

export interface VolunteerOrganization {
  id: number;
  name: string;
  type: string | null;
  city: string | null;
  address: string | null;
  latitude?: number | null;
  longitude?: number | null;
  distanceKm?: number | null;
  introduction: string | null;
  canApply: boolean;
  membershipStatus: number | null;
  applicationStatus: number | null;
  applicationStatusText: string | null;
}

export interface AdoptionRecord {
  applicationId: number;
  animalId: number;
  animalName: string | null;
  animalCoverUrl: string | null;
  animalSize: string | null;
  animalGender: string | null;
  animalSterilized: number | null;
  organizationId: number;
  organizationName: string;
  matchScore: number;
  currentStatus: number;
  currentStatusText: string;
  applyNote: string | null;
  applyAt: string | null;
  updatedAt: string | null;
  trialId: number | null;
  trialStatus: number | null;
  trialStartAt: string | null;
  trialEndAt: string | null;
  agreementId: number | null;
  agreementSignStatus: number | null;
  signedAt: string | null;
  checkinCount: number;
}

export interface AdoptionApplyResult {
  applicationId: number;
  animalId: number;
  currentStatus: number;
  currentStatusText: string;
  duplicated: boolean;
}

export interface AdoptionActiveResult {
  applicationId: number | null;
  animalId: number;
  currentStatus: number | null;
  currentStatusText: string | null;
  active: boolean;
}

export interface AdoptionHistoryItem {
  id: number;
  fromStatus: number | null;
  toStatus: number;
  toStatusText: string;
  operationNote: string | null;
  operationAt: string | null;
}

export interface AdoptionTrialDetail {
  id: number;
  startAt: string | null;
  endAt: string | null;
  status: number | null;
  statusText: string | null;
  evaluation: string | null;
}

export interface AdoptionAgreementDetail {
  id: number;
  agreementType: number | null;
  agreementTypeText: string | null;
  fileUrl: string | null;
  signStatus: number | null;
  signStatusText: string | null;
  signedAt: string | null;
}

export interface AdoptionCheckinItem {
  id: number;
  checkAt: string | null;
  contentText: string | null;
  photoUrl: string | null;
  photoUrls?: string[] | null;
  videoUrl: string | null;
  videoUrls?: string[] | null;
  rating: number | null;
  remark: string | null;
}

export interface AdoptionDetail extends AdoptionRecord {
  trial: AdoptionTrialDetail | null;
  agreement: AdoptionAgreementDetail | null;
  checkinList: AdoptionCheckinItem[];
  historyList: AdoptionHistoryItem[];
}

export type DonationRecordPage = MyBatisPage<DonationRecord>;
export type EventRecordPage = MyBatisPage<EventRecord>;
export type AdoptionRecordPage = MyBatisPage<AdoptionRecord>;
