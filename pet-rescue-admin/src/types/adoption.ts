/** 领养状态更新请求 — 对齐后端 OrgAdoptionStatusUpdateReq */
export interface AdoptionStatusUpdatePayload {
  organizationId: number;
  targetStatus: number;
  operationNote?: string;
  trialStartAt?: string;
  trialEndAt?: string;
  trialEvaluation?: string;
  agreementType?: number;
  agreementFileUrl?: string;
  agreementSignStatus?: number;
  signedAt?: string;
}

/** 领养分页查询 — 对齐后端 OrgAdoptionPageReq */
export interface AdoptionPageQuery {
  pageNo: number;
  pageSize: number;
  organizationId?: number;
  status?: number;
  keyword?: string;
}

/** 领养记录 — 对齐后端 AppAdoptionRecordResp */
export interface AdoptionRecord {
  applicationId: number;
  animalId: number;
  animalName: string;
  animalCoverUrl: string;
  animalSize: string;
  animalGender: string;
  animalSterilized: number;
  organizationId: number;
  organizationName: string;
  userId?: number;
  applicantName?: string;
  applicantPhone?: string;
  matchScore: number;
  currentStatus: number;
  currentStatusText: string;
  applyNote: string;
  applyAt: string;
  updatedAt: string;
  trialId: number;
  trialStatus: number;
  trialStartAt: string;
  trialEndAt: string;
  agreementId: number;
  agreementSignStatus: number;
  signedAt: string;
  checkinCount: number;
}

/** 领养详情 — 对齐后端 AppAdoptionDetailResp */
export interface AdoptionDetail extends AdoptionRecord {
  trial: AdoptionTrial | null;
  agreement: AdoptionAgreement | null;
  checkinList: AdoptionCheckin[];
  historyList: AdoptionHistory[];
}

export interface AdoptionTrial {
  id: number;
  startAt: string;
  endAt: string;
  status: number;
  statusText: string;
  evaluation: string;
}

export interface AdoptionAgreement {
  id: number;
  agreementType: number;
  agreementTypeText: string;
  fileUrl: string;
  signStatus: number;
  signStatusText: string;
  signedAt: string;
}

export interface AdoptionCheckin {
  id: number;
  checkAt: string;
  contentText: string;
  photoUrl: string;
  photoUrls: string[];
  videoUrl: string;
  videoUrls: string[];
  rating: number;
  remark: string;
}

export interface AdoptionHistory {
  id: number;
  fromStatus: number;
  toStatus: number;
  toStatusText: string;
  operationNote: string;
  operationAt: string;
}

export interface AdoptionCheckinPageQuery {
  pageNo: number;
  pageSize: number;
  organizationId?: number;
  status?: number;
  keyword?: string;
}

export interface AdoptionCheckinRecord {
  id: number;
  applicationId: number;
  organizationId: number;
  userId: number;
  applicantName: string | null;
  applicantPhone: string | null;
  animalId: number;
  animalName: string | null;
  animalCoverUrl: string | null;
  currentStatus: number;
  currentStatusText: string;
  checkAt: string | null;
  contentText: string | null;
  photoUrls: string[];
  videoUrls: string[];
  rating: number | null;
  remark: string | null;
}

export interface AdoptionCheckinSummaryRecord {
  applicationId: number;
  organizationId: number;
  userId: number;
  applicantName: string | null;
  applicantPhone: string | null;
  animalId: number;
  animalName: string | null;
  animalCoverUrl: string | null;
  currentStatus: number;
  currentStatusText: string;
  checkinCount: number;
  latestCheckinId: number | null;
  latestCheckAt: string | null;
  latestContentText: string | null;
  latestPhotoCount: number;
  latestVideoCount: number;
  latestRating: number | null;
  latestRemark: string | null;
}

export interface AdoptionCheckinRemarkPayload {
  organizationId: number;
  remark?: string;
}
