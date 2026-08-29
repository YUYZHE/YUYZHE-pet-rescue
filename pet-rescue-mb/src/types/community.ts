import type { MyBatisPage } from './animal';

export interface CommunityCheckin {
  id: number;
  applicationId: number;
  userId: number;
  username: string;
  animalId: number;
  animalName: string | null;
  animalCoverUrl: string | null;
  organizationId: number;
  contentText: string | null;
  photoUrls: string[];
  videoUrls: string[];
  rating: number | null;
  checkAt: string;
}

export type CommunityCheckinPage = MyBatisPage<CommunityCheckin>;
