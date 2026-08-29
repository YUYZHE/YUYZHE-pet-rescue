import request from '@/utils/request';
import type {
  AppAnimalDetail,
  AppAnimalDetailContext,
  AppAnimalPage,
  AppRecommendationExplanation,
  AppRecommendedAnimalPage,
  FavoriteAnimal,
  MyBatisPage
} from '@/types/animal';

export const getAnimalsPageApi = (
  params: {
    pageNo?: number;
    pageSize?: number;
    species?: string;
    keyword?: string;
    gender?: string;
    size?: string;
    sterilized?: number;
    vaccinationStatus?: string;
    city?: string;
    ageMinMonths?: number;
    ageMaxMonths?: number;
    latitude?: number;
    longitude?: number;
  } = {}
) => {
  return request.get<any, { code: number; msg: string; data: AppAnimalPage }>('/app/animals/page', { params });
};

export const getAnimalDetailApi = (id: number) => {
  return request.get<any, { code: number; msg: string; data: AppAnimalDetail }>(`/app/animals/${id}`);
};

export const getAnimalDetailContextApi = (
  id: number,
  params: { city?: string; latitude?: number; longitude?: number } = {}
) => {
  return request.get<any, { code: number; msg: string; data: AppAnimalDetailContext }>(`/app/animals/${id}/context`, { params });
};

export const getRecommendedAnimalsPageApi = (
  params: { pageNo?: number; pageSize?: number; refresh?: boolean; city?: string; latitude?: number; longitude?: number } = {}
) => {
  return request.get<any, { code: number; msg: string; data: AppRecommendedAnimalPage }>('/app/recommendations/animals/page', { params });
};

export const getAnimalRecommendationExplanationApi = (
  animalId: number,
  params: { refresh?: boolean; city?: string; latitude?: number; longitude?: number } = {}
) => {
  return request.get<any, { code: number; msg: string; data: AppRecommendationExplanation | null }>(
    `/app/recommendations/animals/${animalId}/explanation`,
    { params }
  );
};

export const getFavoriteAnimalsApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, any>('/app/user/favorites/page', { params });
};

export const favoriteAnimalApi = (animalId: number) => {
  return request.post<any, any>(`/app/animals/${animalId}/favorite`);
};

export const unfavoriteAnimalApi = (animalId: number) => {
  return request.delete<any, any>(`/app/animals/${animalId}/favorite`);
};

export const getFavoriteStatusApi = (animalId: number) => {
  return request.get<any, any>(`/app/animals/${animalId}/favorite/status`);
};

export const recordAnimalInteractionApi = (animalId: number, actionType: 'view' | 'favorite' | 'apply' | 'skip' | 'share') => {
  return request.post<any, { code: number; msg: string; data: null }>(`/app/animals/${animalId}/interactions/${actionType}`);
};

export type FavoriteAnimalsPage = MyBatisPage<FavoriteAnimal>;
