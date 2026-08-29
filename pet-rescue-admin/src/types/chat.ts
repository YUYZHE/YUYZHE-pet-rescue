export interface ChatSession {
  sessionId: number;
  userId: number;
  userName: string | null;
  userAvatar: string | null;
  applicationId: number | null;
  animalId: number | null;
  animalName: string | null;
  animalCoverUrl: string | null;
  organizationId: number;
  organizationName: string | null;
  lastMessagePreview: string | null;
  lastMessageAt: string | null;
  unreadCount: number | null;
  status: number;
  createdAt: string;
}

export interface ChatMessage {
  id: number;
  sessionId: number;
  senderId: number;
  senderName: string | null;
  senderAvatar: string | null;
  senderType: 'user' | 'org_admin';
  fromSelf: boolean | null;
  content: string | null;
  contentType: 'text' | 'image' | 'file' | 'video';
  attachmentObjectName: string | null;
  attachmentUrl: string | null;
  attachmentName: string | null;
  attachmentSize: number | null;
  attachmentMimeType: string | null;
  sendAt: string;
}

export interface ChatMessageSendPayload {
  contentType?: 'text' | 'image' | 'file' | 'video';
  content?: string;
  attachmentObjectName?: string;
  attachmentName?: string;
  attachmentSize?: number;
  attachmentMimeType?: string;
}

export interface ChatMessagePageQuery {
  organizationId: number;
  pageNo?: number;
  pageSize?: number;
}

export interface ChatSessionPageQuery {
  organizationId: number;
  pageNo?: number;
  pageSize?: number;
  status?: number;
}

export interface ChatConsultationCreatePayload {
  organizationId: number;
  applicationId: number;
  userId: number;
  animalId: number;
}
