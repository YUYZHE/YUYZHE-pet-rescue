export interface OrgStaff {
  id: number;
  organizationId: number;
  userId: number;
  username?: string;
  phone?: string;
  email?: string;
  roleType: 'owner' | 'admin' | 'staff';
  roleTypeText: string;
  status: number;
  statusText: string;
  assignedAt?: string;
}

export interface OrgStaffPageQuery {
  organizationId?: number;
  pageNo: number;
  pageSize: number;
  keyword?: string;
  status?: number;
}

export interface OrgStaffCreatePayload {
  organizationId: number;
  accountType: 'phone' | 'email';
  account: string;
  countryCode?: string;
  roleType: 'admin' | 'staff';
}

export interface OrgStaffUpdatePayload {
  roleType: 'owner' | 'admin' | 'staff';
  status: number;
}
