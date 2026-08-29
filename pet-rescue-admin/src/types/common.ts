/** 领养申请状态 — 与后端 AdoptionStatusEnum 对齐 */
export const AdoptionStatus = {
  PENDING_REVIEW: 0,
  SCHEDULED: 1,
  INTERVIEW: 2,
  TRIAL: 3,
  PENDING_CONFIRM: 4,
  APPROVED: 5,
  REJECTED: 6,
  CANCELLED: 7
} as const;

export type AdoptionStatus = (typeof AdoptionStatus)[keyof typeof AdoptionStatus];

/** 动物性别 */
export const AnimalGender = {
  UNKNOWN: 0,
  MALE: 1,
  FEMALE: 2
} as const;

export type AnimalGender = (typeof AnimalGender)[keyof typeof AnimalGender];

/** 动物状态 — 对齐数据库 pr_animal.status */
export const AnimalStatus = {
  DRAFT: 0,
  ADOPTABLE: 1,
  RESERVED: 2,
  TRIAL: 3,
  ADOPTED: 4,
  OFFLINE: 5
} as const;

export type AnimalStatus = (typeof AnimalStatus)[keyof typeof AnimalStatus];

/** 动物物种 */
export const AnimalSpecies = {
  DOG: 'DOG',
  CAT: 'CAT',
  OTHER: 'OTHER'
} as const;

export type AnimalSpecies = (typeof AnimalSpecies)[keyof typeof AnimalSpecies];

/** 用户状态 */
export const UserStatus = {
  DISABLED: 0,
  ACTIVE: 1,
  LOCKED: 2
} as const;

export type UserStatus = (typeof UserStatus)[keyof typeof UserStatus];

/** 通用字典项 */
export interface DictOption {
  label: string;
  value: string | number;
  color?: string;
}
