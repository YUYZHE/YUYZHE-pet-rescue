import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type {
  OrgEvent,
  OrgEventPageQuery,
  OrgEventParticipant,
  OrgEventParticipantPageQuery,
  OrgEventSavePayload
} from '@/types/event';

export const getOrgEventPageApi = (data: OrgEventPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgEvent>>>('/org-admin/events/page', data);
};

export const getOrgEventDetailApi = (id: number, organizationId: number) => {
  return request.get<unknown, ApiResponse<OrgEvent>>(`/org-admin/events/${id}`, {
    params: { organizationId }
  });
};

export const createOrgEventApi = (data: OrgEventSavePayload) => {
  return request.post<unknown, ApiResponse<OrgEvent>>('/org-admin/events', data);
};

export const updateOrgEventApi = (id: number, data: OrgEventSavePayload) => {
  return request.put<unknown, ApiResponse<OrgEvent>>(`/org-admin/events/${id}`, data);
};

export const updateOrgEventStatusApi = (id: number, data: { organizationId: number; status: number }) => {
  return request.put<unknown, ApiResponse<OrgEvent>>(`/org-admin/events/${id}/status`, data);
};

export const getOrgEventParticipantPageApi = (eventId: number, data: OrgEventParticipantPageQuery) => {
  return request.post<unknown, ApiResponse<PageResult<OrgEventParticipant>>>(`/org-admin/events/${eventId}/participants/page`, data);
};

export const auditOrgEventParticipantApi = (
  eventId: number,
  participantId: number,
  data: { organizationId: number; status: number; remark?: string }
) => {
  return request.post<unknown, ApiResponse<OrgEventParticipant>>(
    `/org-admin/events/${eventId}/participants/${participantId}/audit`,
    data
  );
};
