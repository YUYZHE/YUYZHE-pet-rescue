/** 机构端动物列表响应 — 对齐后端 OrgAnimalResp（继承 AppAnimalListResp） */
export interface OrgAnimal {
  id: number;
  name: string;
  species: string;
  breed: string;
  gender: string;
  birthDate: string;
  ageText: string;
  color: string;
  weightKg: number;
  size: string;
  healthStatus: string;
  sterilized: number;
  vaccinationStatus: string;
  status: number;
  statusText: string;
  organizationId: number;
  organizationName: string;
  coverUrl: string;
  createdAt: string;
  // 扩展字段 — 对齐 AppAnimalListResp 中的额外字段
  rescueDate?: string;
  intakeReason?: string;
  viewCount?: number;
  activityLevel?: number;
  careDifficulty?: number;
  goodWithChildren?: number;
  goodWithElderly?: number;
  needCompanyLevel?: number;
  distanceKm?: number;
}

/** 动物状态统计 */
export interface AnimalStatusCount {
  status: number;
  count: number;
}

/** 动物详情（含媒体和健康记录） — 对齐后端 OrgAnimalDetailResp */
export interface AnimalDetail extends OrgAnimal {
  mediaList?: AnimalMedia[];
  latestHealthRecord?: AnimalHealthRecord | null;
  activeApplicationCount?: number;
}

/** 动物媒体 */
export interface AnimalMedia {
  id: number;
  animalId: number;
  /** 预签名URL（渲染用） */
  mediaUrl: string;
  /** MinIO对象名（编辑/删除用） */
  objectName?: string;
  mediaType: string;
  description?: string;
  isCover: number;
  uploadedBy?: number;
  uploadedAt?: string;
}

/** 动物健康记录 */
export interface AnimalHealthRecord {
  id: number;
  animalId: number;
  examinationDate: string;
  veterinarian?: string;
  weightKg?: number;
  healthDetails?: string;
  vaccinesAdministered?: string;
  surgeryDetails?: string;
  remark?: string;
  createdAt?: string;
}

/** 机构端动物分页查询 — 对齐后端 OrgAnimalPageReq */
export interface AnimalPageQuery {
  pageNo: number;
  pageSize: number;
  species?: string;
  status?: number;
  keyword?: string;
}

/** 机构端动物新增/编辑 — 对齐后端 OrgAnimalSaveReq */
export interface AnimalSavePayload {
  id?: number;
  name: string;
  species: string;
  breed?: string;
  gender?: string;
  size?: string;
  birthDate?: string;
  color?: string;
  weightKg?: number;
  rescueDate?: string;
  coverObjectName?: string;
  status?: number;
  // 健康与特征
  healthStatus?: string;
  sterilized?: number;
  vaccinationStatus?: string;
  intakeReason?: string;
  // 行为特征
  activityLevel?: number;
  careDifficulty?: number;
  goodWithChildren?: number;
  goodWithElderly?: number;
  needCompanyLevel?: number;
}
