export interface OrganizationApplication {
  id: number;
  applicantUserId: number;
  applicationType: 'new_org' | 'bind_existing';
  targetOrganizationId?: number;
  organizationName: string;
  organizationType?: string;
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
  proofFiles?: string[];
  reason?: string;
  status: number;
  statusText: string;
  reviewRemark?: string;
  reviewerUserId?: number;
  reviewedAt?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface OrganizationApplicationPage {
  records: OrganizationApplication[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

export interface OrganizationApplicationCreatePayload {
  applicationType: 'new_org' | 'bind_existing';
  targetOrganizationId?: number;
  organizationName: string;
  organizationType?: string;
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
  proofFiles?: string[];
  reason?: string;
}
