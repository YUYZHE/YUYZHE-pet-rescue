export interface FavoriteAnimal {
  animalId: number;
  name: string;
  species: string | null;
  breed: string | null;
  gender: string | null;
  age?: string | null;
  size: string | null;
  status: number;
  statusText: string;
  organizationId: number | null;
  organizationName: string | null;
  city?: string | null;
  coverUrl: string | null;
  photoUrls?: string[] | null;
  actionAt?: string | null;
  favoritedAt: string | null;
}

export interface MyBatisPage<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages?: number;
}

export interface AppAnimal {
  id: number;
  name: string;
  species: string | null;
  breed: string | null;
  gender: string | null;
  birthDate: string | null;
  ageText: string | null;
  color: string | null;
  weightKg: number | null;
  size: string | null;
  healthStatus: string | null;
  sterilized: number | null;
  vaccinationStatus: string | null;
  status: number;
  statusText: string;
  organizationId: number | null;
  organizationName: string | null;
  city: string | null;
  distanceKm?: number | null;
  coverUrl: string | null;
  createdAt: string | null;
  score?: number | null;
  matchPercent?: number | null;
  reason?: string | null;
  tags?: string[] | null;
}

export interface AppAnimalMedia {
  id: number;
  mediaType: string | null;
  url: string | null;
  description: string | null;
  isCover: number | null;
}

export interface AppAnimalHealthSummary {
  id: number;
  examinationDate: string | null;
  weightKg: number | null;
  healthDetails: string | null;
  vaccinesAdministered: string | null;
  surgeryDetails: string | null;
  updatedAt: string | null;
}

export interface AppAnimalDetail extends AppAnimal {
  rescueDate: string | null;
  intakeReason: string | null;
  viewCount: number | null;
  address: string | null;
  latitude?: number | null;
  longitude?: number | null;
  contactPhone: string | null;
  introduction: string | null;
  mediaList: AppAnimalMedia[];
  latestHealthRecord: AppAnimalHealthSummary | null;
}

export type AppAnimalPage = MyBatisPage<AppAnimal>;

export interface AppRecommendationDimension {
  key: string | null;
  name: string | null;
  matchPercent: number | null;
  reason: string | null;
}

export interface AppRecommendationExplanation {
  animalId: number;
  score: number | null;
  matchPercent: number | null;
  reason: string | null;
  tags: string[] | null;
  dimensions: AppRecommendationDimension[] | null;
}

export interface AppAnimalDetailContext {
  animal: AppAnimalDetail;
  favorited: boolean | null;
  activeApplication: import('./my').AdoptionActiveResult | null;
  recommendationExplanation: AppRecommendationExplanation | null;
}

export interface AppRecommendedAnimal {
  animalId: number;
  name: string;
  species: string | null;
  breed: string | null;
  gender: string | null;
  ageText: string | null;
  size: string | null;
  status: number;
  statusText: string;
  organizationId: number | null;
  organizationName: string | null;
  city?: string | null;
  distanceKm?: number | null;
  coverUrl: string | null;
  score: number | null;
  matchPercent: number | null;
  reason: string | null;
  tags: string[] | null;
}

export type AppRecommendedAnimalPage = MyBatisPage<AppRecommendedAnimal>;

export interface AppOrganizationDetail {
  id: number;
  name: string;
  type: string | null;
  contactName: string | null;
  contactPhone: string | null;
  contactEmail: string | null;
  province: string | null;
  city: string | null;
  address: string | null;
  latitude: number | null;
  longitude: number | null;
  introduction: string | null;
  adoptableAnimalCount: number | null;
}
