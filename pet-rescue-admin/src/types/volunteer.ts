export interface VolunteerApplicationPageQuery {
  organizationId?: number;
  status?: number;
  keyword?: string;
  pageNo: number;
  pageSize: number;
}

export interface VolunteerApplicationRecord {
  id: number;
  userId: number;
  username?: string;
  realName?: string;
  phone?: string;
  email?: string;
  city?: string;
  occupation?: string;
  organizationId: number;
  reason?: string;
  status: number;
  statusText?: string;
  applyAt?: string;
  updatedAt?: string;
}

export interface VolunteerAuditPayload {
  organizationId: number;
  status: number;
  auditNote?: string;
}

export interface VolunteerMemberPageQuery {
  organizationId?: number;
  status?: number;
  keyword?: string;
  pageNo: number;
  pageSize: number;
}

export interface VolunteerMember {
  id: number;
  userId: number;
  username?: string;
  realName?: string;
  phone?: string;
  email?: string;
  city?: string;
  occupation?: string;
  organizationId: number;
  roleName?: string;
  status: number;
  statusText?: string;
  totalHours?: number;
  joinedAt?: string;
}

export interface VolunteerUpdatePayload {
  organizationId: number;
  roleName?: string;
  totalHours?: number;
  status?: number;
}
