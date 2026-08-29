import request from '@/utils/request';
import type { ApiResponse, PageResult } from '@/types/api';
import type {
  ChatConsultationCreatePayload,
  ChatMessage,
  ChatMessageSendPayload,
  ChatMessagePageQuery,
  ChatSession,
  ChatSessionPageQuery
} from '@/types/chat';

export const createChatConsultationApi = (data: ChatConsultationCreatePayload) => {
  return request.post<unknown, ApiResponse<ChatSession>>('/org-admin/chats/consultations', data);
};

export const getChatSessionPageApi = (params: ChatSessionPageQuery) => {
  return request.get<unknown, ApiResponse<PageResult<ChatSession>>>('/org-admin/chats/sessions/page', { params });
};

export const getChatSessionDetailApi = (sessionId: number, organizationId: number) => {
  return request.get<unknown, ApiResponse<ChatSession>>(`/org-admin/chats/sessions/${sessionId}`, {
    params: { organizationId }
  });
};

export const getChatMessagesApi = (sessionId: number, params: ChatMessagePageQuery) => {
  return request.get<unknown, ApiResponse<PageResult<ChatMessage>>>(`/org-admin/chats/sessions/${sessionId}/messages`, { params });
};

export const sendChatMessageApi = (sessionId: number, organizationId: number, payload: ChatMessageSendPayload) => {
  return request.post<unknown, ApiResponse<ChatMessage>>(`/org-admin/chats/sessions/${sessionId}/messages`, {
    organizationId,
    contentType: payload.contentType || 'text',
    content: payload.content || '',
    attachmentObjectName: payload.attachmentObjectName,
    attachmentName: payload.attachmentName,
    attachmentSize: payload.attachmentSize,
    attachmentMimeType: payload.attachmentMimeType
  });
};

export const markChatSessionReadApi = (sessionId: number, organizationId: number) => {
  return request.post<unknown, ApiResponse<null>>(`/org-admin/chats/sessions/${sessionId}/read`, null, {
    params: { organizationId }
  });
};

export const closeChatSessionApi = (sessionId: number, organizationId: number) => {
  return request.put<unknown, ApiResponse<null>>(`/org-admin/chats/sessions/${sessionId}/close`, null, {
    params: { organizationId }
  });
};
