import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { ChatMessageSendPayload } from '@/types/chat';

export interface ChatSocketHandlers {
  onMessage?: (payload: any) => void;
  onSession?: (payload: any) => void;
  onRead?: (payload: any) => void;
}

export interface ChatSocketOptions extends ChatSocketHandlers {
  token: string;
  tokenPrefix?: string;
  tokenName?: string;
  scope?: 'app' | 'org';
}

export class ChatSocketClient {
  private client: Client | null = null;
  private handlers: ChatSocketHandlers;
  private options: ChatSocketOptions;

  constructor(options: ChatSocketOptions) {
    this.options = options;
    this.handlers = options;
  }

  connect() {
    if (this.client?.active || !this.options.token) return;

    const socketUrl = resolveSocketUrl();
    const authorization = `${this.options.tokenPrefix || 'Bearer'} ${this.options.token}`;
    this.client = new Client({
      webSocketFactory: () => new SockJS(socketUrl),
      connectHeaders: {
        [this.options.tokenName || 'Authorization']: authorization,
        Authorization: authorization
      },
      reconnectDelay: 3000,
      debug: () => undefined,
      onConnect: () => {
        const scope = this.options.scope || 'app';
        this.client?.subscribe(`/user/queue/chat/${scope}/messages`, (message) => this.dispatch(message, this.handlers.onMessage));
        this.client?.subscribe(`/user/queue/chat/${scope}/sessions`, (message) => this.dispatch(message, this.handlers.onSession));
        this.client?.subscribe('/user/queue/chat/read', (message) => this.dispatch(message, this.handlers.onRead));
      }
    });
    this.client.activate();
  }

  disconnect() {
    this.client?.deactivate();
    this.client = null;
  }

  isConnected() {
    return Boolean(this.client?.connected);
  }

  sendMessage(sessionId: number, payload: ChatMessageSendPayload) {
    if (!this.client?.connected) return false;
    const scope = this.options.scope || 'app';
    this.client.publish({
      destination: `/app/chat/${scope}/send`,
      body: JSON.stringify({
        sessionId,
        contentType: payload.contentType || 'text',
        senderType: scope === 'org' ? 'org_admin' : 'user',
        content: payload.content || '',
        attachmentObjectName: payload.attachmentObjectName,
        attachmentName: payload.attachmentName,
        attachmentSize: payload.attachmentSize,
        attachmentMimeType: payload.attachmentMimeType
      })
    });
    return true;
  }

  markRead(sessionId: number) {
    if (!this.client?.connected) return false;
    const scope = this.options.scope || 'app';
    this.client.publish({
      destination: `/app/chat/${scope}/read`,
      body: JSON.stringify({
        sessionId,
        senderType: scope === 'org' ? 'org_admin' : 'user'
      })
    });
    return true;
  }

  private dispatch(message: IMessage, handler?: (payload: any) => void) {
    if (!handler) return;
    try {
      handler(JSON.parse(message.body));
    } catch {
      // 忽略格式异常，避免单条坏消息影响连接。
    }
  }
}

function resolveSocketUrl() {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
  if (baseUrl.startsWith('http://') || baseUrl.startsWith('https://')) {
    return `${baseUrl.replace(/\/$/, '')}/ws`;
  }
  return `${window.location.origin}${baseUrl.replace(/\/$/, '')}/ws`;
}
