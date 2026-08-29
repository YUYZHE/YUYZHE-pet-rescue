export interface PlatformUser {
  id: number;
  username: string;
  phone?: string;
  email?: string;
  realName?: string;
  avatar?: string;
  status: number;
  statusText: string;
  registeredFrom?: string;
  lastLoginAt?: string;
  createdAt?: string;
  roleCodes: string[];
  roleNames: string[];
}

export interface PlatformOrganization {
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
  createdAt?: string;
  updatedAt?: string;
}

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

export interface PlatformDashboardRecentItem {
  id: number;
  type: string;
  title: string;
  subtitle?: string;
  status?: number;
  statusText?: string;
  amount?: number;
  occurredAt?: string;
  targetPath?: string;
}

export interface PlatformDashboardSummary {
  userTotal: number;
  activeUserTotal: number;
  organizationTotal: number;
  activeOrganizationTotal: number;
  pendingOrganizationApplicationTotal: number;
  pendingAdoptionApplicationTotal: number;
  pendingVolunteerApplicationTotal: number;
  animalTotal: number;
  availableAnimalTotal: number;
  eventTotal: number;
  donationCampaignTotal: number;
  donationAmountTotal: number;
  recentOrganizationApplications: PlatformDashboardRecentItem[];
  recentAdoptionApplications: PlatformDashboardRecentItem[];
  recentDonationRecords: PlatformDashboardRecentItem[];
  recentEvents: PlatformDashboardRecentItem[];
}
