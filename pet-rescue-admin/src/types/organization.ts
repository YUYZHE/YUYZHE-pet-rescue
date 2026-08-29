export interface OrganizationProfile {
  id: number;
  name: string;
  type?: string;
  licenseCode?: string;
  contactName?: string;
  contactPhone?: string;
  contactEmail?: string;
  province?: string;
  city?: string;
  address?: string;
  latitude?: number;
  longitude?: number;
  introduction?: string;
  status: number;
  statusText: string;
  createdAt: string;
  updatedAt?: string;
}

export interface OrganizationUpdatePayload {
  name: string;
  type?: string;
  licenseCode?: string;
  contactName?: string;
  contactPhone?: string;
  contactEmail?: string;
  province?: string;
  city?: string;
  address?: string;
  latitude?: number;
  longitude?: number;
  introduction?: string;
}
