import { defineStore } from 'pinia';
import type { TagViewItem } from '@/types/menu';

export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: false,
    breadcrumbs: [] as string[],
    tagViews: [] as TagViewItem[],
    cachedViews: [] as string[]
  }),

  getters: {
    currentTagViews: (state) => state.tagViews
  },

  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed;
    },

    setBreadcrumbs(items: string[]) {
      this.breadcrumbs = items;
    },

    addTagView(view: TagViewItem) {
      const exists = this.tagViews.some((item) => item.path === view.path);
      if (!exists) {
        this.tagViews.push(view);
      }
      if (!this.cachedViews.includes(view.name)) {
        this.cachedViews.push(view.name);
      }
    },

    removeTagView(path: string) {
      const index = this.tagViews.findIndex((item) => item.path === path);
      if (index !== -1) {
        const [removed] = this.tagViews.splice(index, 1);
        const cacheIdx = this.cachedViews.indexOf(removed.name);
        if (cacheIdx !== -1) {
          this.cachedViews.splice(cacheIdx, 1);
        }
      }
    },

    closeOtherTagViews(path: string) {
      const current = this.tagViews.find((item) => item.path === path);
      this.cachedViews = current ? [current.name] : [];
      this.tagViews = current ? [current] : [];
    },

    closeAllTagViews() {
      this.tagViews = [];
      this.cachedViews = [];
    }
  }
});
