import { defineStore } from 'pinia';

export const useChatStore = defineStore('chat', {
  state: () => ({
    unreadCount: 0
  }),

  actions: {
    setUnreadCount(value: number) {
      this.unreadCount = Math.max(0, Number(value || 0));
    },

    clearUnreadCount() {
      this.unreadCount = 0;
    }
  }
});
