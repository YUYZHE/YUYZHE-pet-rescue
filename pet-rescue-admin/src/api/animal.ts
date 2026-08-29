import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type { AnimalDetail, AnimalHealthRecord, AnimalMedia, AnimalPageQuery, AnimalSavePayload, AnimalStatusCount, OrgAnimal } from '@/types/animal';

/** 分页查询本机构动物 */
export const getAnimalPageApi = (params: AnimalPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgAnimal>>>('/org-admin/animals/page', params);
};

/** 获取动物详情（含媒体和健康记录） */
export const getAnimalDetailApi = (id: number) => {
  return request.get<unknown, ApiResponse<AnimalDetail>>(`/org-admin/animals/${id}`);
};

/** 新增动物 */
export const createAnimalApi = (data: AnimalSavePayload) => {
  return request.post<unknown, ApiResponse<OrgAnimal>>('/org-admin/animals', data);
};

/** 编辑动物 */
export const updateAnimalApi = (id: number, data: AnimalSavePayload) => {
  return request.put<unknown, ApiResponse<OrgAnimal>>(`/org-admin/animals/${id}`, data);
};

/** 变更动物状态（发布/下架等） */
export const updateAnimalStatusApi = (id: number, status: number) => {
  return request.put<unknown, ApiResponse<OrgAnimal>>(`/org-admin/animals/${id}/status`, { status });
};

/** 软删除动物 */
export const deleteAnimalApi = (id: number) => {
  return request.delete<unknown, ApiResponse<null>>(`/org-admin/animals/${id}`);
};

/** 获取本机构动物各状态数量统计 */
export const getAnimalStatusCountApi = () => {
  return request.get<unknown, ApiResponse<AnimalStatusCount[]>>('/org-admin/animals/status-count');
};

/** 关联媒体到动物（上传MinIO后调用） */
export const addAnimalMediaApi = (animalId: number, data: { objectName: string; mediaType: string; description?: string; isCover?: number }) => {
  return request.post<unknown, ApiResponse<AnimalMedia>>(`/org-admin/animals/${animalId}/media`, data);
};

/** 删除动物媒体 */
export const deleteAnimalMediaApi = (animalId: number, mediaId: number) => {
  return request.delete<unknown, ApiResponse<null>>(`/org-admin/animals/${animalId}/media/${mediaId}`);
};

/** 设置封面 */
export const setAnimalMediaCoverApi = (animalId: number, mediaId: number) => {
  return request.put<unknown, ApiResponse<null>>(`/org-admin/animals/${animalId}/media/${mediaId}/cover`);
};

/** 获取健康记录列表 */
export const getAnimalHealthRecordsApi = (animalId: number) => {
  return request.get<unknown, ApiResponse<AnimalHealthRecord[]>>(`/org-admin/animals/${animalId}/health-records`);
};

/** 新增健康记录 */
export const addAnimalHealthRecordApi = (animalId: number, data: Omit<AnimalHealthRecord, 'id' | 'animalId' | 'createdAt'>) => {
  return request.post<unknown, ApiResponse<AnimalHealthRecord>>(`/org-admin/animals/${animalId}/health-records`, data);
};

/** 编辑健康记录 */
export const updateAnimalHealthRecordApi = (animalId: number, recordId: number, data: Omit<AnimalHealthRecord, 'id' | 'animalId' | 'createdAt'>) => {
  return request.put<unknown, ApiResponse<AnimalHealthRecord>>(`/org-admin/animals/${animalId}/health-records/${recordId}`, data);
};

/** 删除健康记录 */
export const deleteAnimalHealthRecordApi = (animalId: number, recordId: number) => {
  return request.delete<unknown, ApiResponse<null>>(`/org-admin/animals/${animalId}/health-records/${recordId}`);
};
