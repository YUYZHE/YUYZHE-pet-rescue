import request from '@/utils/request';
import type { ChatMessage, ChatMessagePage, ChatMessageSendPayload, ChatSession, ChatSessionPage } from '@/types/chat';

export const createAnimalConsultationApi = (animalId: number) => {
  return request.post<any, { code: number; msg: string; data: ChatSession }>('/app/user/chats/consultations', { animalId });
};

export const getChatSessionsPageApi = (params: { pageNo?: number; pageSize?: number } = {}) => {
  return request.get<any, { code: number; msg: string; data: ChatSessionPage }>('/app/user/chats/sessions/page', { params });
};

export const getChatSessionDetailApi = (sessionId: number) => {
  return request.get<any, { code: number; msg: string; data: ChatSession }>(`/app/user/chats/sessions/${sessionId}`);
};

export const getChatMessagesPageApi = (
  sessionId: number,
  params: { pageNo?: number; pageSize?: number } = {}
) => {
  return request.get<any, { code: number; msg: string; data: ChatMessagePage }>(`/app/user/chats/sessions/${sessionId}/messages`, { params });
};

export const sendChatMessageApi = (sessionId: number, payload: ChatMessageSendPayload) => {
  return request.post<any, { code: number; msg: string; data: ChatMessage }>(`/app/user/chats/sessions/${sessionId}/messages`, {
    contentType: payload.contentType || 'text',
    content: payload.content || '',
    attachmentObjectName: payload.attachmentObjectName,
    attachmentName: payload.attachmentName,
    attachmentSize: payload.attachmentSize,
    attachmentMimeType: payload.attachmentMimeType
  });
};

export const markChatSessionReadApi = (sessionId: number) => {
  return request.post<any, { code: number; msg: string; data: null }>(`/app/user/chats/sessions/${sessionId}/read`);
};

export const getChatUnreadCountApi = () => {
  return request.get<any, { code: number; msg: string; data: number }>('/app/user/chats/unread-count');
};
