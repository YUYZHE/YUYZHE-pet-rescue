export interface ChatSession {
  sessionId: number;
  businessType: string | null;
  sessionName: string | null;
  animalId: number | null;
  animalName: string | null;
  animalCoverUrl: string | null;
  organizationId: number | null;
  organizationName: string | null;
  peerName: string | null;
  lastMessagePreview: string | null;
  lastMessageAt: string | null;
  unreadCount: number | null;
}

export interface ChatMessage {
  id: number;
  sessionId: number;
  senderId: number;
  senderName: string | null;
  senderAvatar: string | null;
  senderType: 'user' | 'org_admin' | string | null;
  fromSelf: boolean | null;
  contentType: 'text' | 'image' | 'file' | 'video' | string;
  content: string | null;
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

export interface MyBatisPage<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages?: number;
}

export type ChatSessionPage = MyBatisPage<ChatSession>;

export type ChatMessagePage = MyBatisPage<ChatMessage>;
