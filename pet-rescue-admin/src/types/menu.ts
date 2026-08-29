import type { Component } from 'vue';

/** 侧边栏菜单项 */
export interface SidebarMenuItem {
  routeName: string;
  path: string;
  label: string;
  icon: Component;
  children?: SidebarMenuItem[];
}

/** 标签页视图项 */
export interface TagViewItem {
  path: string;
  name: string;
  title: string;
  query?: Record<string, string>;
}
