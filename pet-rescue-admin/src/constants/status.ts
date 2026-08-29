import { AdoptionStatus, AnimalGender, AnimalSpecies, AnimalStatus } from '@/types/common';
import type { DictOption } from '@/types/common';

export const adoptionStatusMap: Record<AdoptionStatus, string> = {
  [AdoptionStatus.PENDING_REVIEW]: '待审核',
  [AdoptionStatus.SCHEDULED]: '已安排面谈',
  [AdoptionStatus.INTERVIEW]: '面谈中',
  [AdoptionStatus.TRIAL]: '试养中',
  [AdoptionStatus.PENDING_CONFIRM]: '待确认',
  [AdoptionStatus.APPROVED]: '已通过',
  [AdoptionStatus.REJECTED]: '已拒绝',
  [AdoptionStatus.CANCELLED]: '已取消'
};

export const adoptionStatusColorMap: Record<AdoptionStatus, string> = {
  [AdoptionStatus.PENDING_REVIEW]: 'warning',
  [AdoptionStatus.SCHEDULED]: 'primary',
  [AdoptionStatus.INTERVIEW]: 'primary',
  [AdoptionStatus.TRIAL]: 'info',
  [AdoptionStatus.PENDING_CONFIRM]: 'warning',
  [AdoptionStatus.APPROVED]: 'success',
  [AdoptionStatus.REJECTED]: 'danger',
  [AdoptionStatus.CANCELLED]: 'info'
};

export const adoptionStatusOptions: DictOption[] = Object.entries(adoptionStatusMap).map(([value, label]) => ({
  value: Number(value),
  label,
  color: adoptionStatusColorMap[Number(value) as AdoptionStatus]
}));

export const animalGenderMap: Record<AnimalGender, string> = {
  [AnimalGender.UNKNOWN]: '未知',
  [AnimalGender.MALE]: '公',
  [AnimalGender.FEMALE]: '母'
};

export const animalSpeciesMap: Record<AnimalSpecies, string> = {
  [AnimalSpecies.DOG]: '狗',
  [AnimalSpecies.CAT]: '猫',
  [AnimalSpecies.OTHER]: '其他'
};

export const animalStatusMap: Record<AnimalStatus, string> = {
  [AnimalStatus.DRAFT]: '草稿',
  [AnimalStatus.ADOPTABLE]: '可领养',
  [AnimalStatus.RESERVED]: '已预约',
  [AnimalStatus.TRIAL]: '试养中',
  [AnimalStatus.ADOPTED]: '已领养',
  [AnimalStatus.OFFLINE]: '已下架'
};

export const animalStatusColorMap: Record<AnimalStatus, string> = {
  [AnimalStatus.DRAFT]: 'info',
  [AnimalStatus.ADOPTABLE]: 'success',
  [AnimalStatus.RESERVED]: 'warning',
  [AnimalStatus.TRIAL]: '',
  [AnimalStatus.ADOPTED]: 'primary',
  [AnimalStatus.OFFLINE]: 'danger'
};
