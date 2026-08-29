import { computed, ref } from 'vue';

export type PreviewMediaType = 'image' | 'video';

export interface PreviewMediaItem {
  type: PreviewMediaType;
  url: string;
  title?: string | null;
  poster?: string | null;
}

const visible = ref(false);
const items = ref<PreviewMediaItem[]>([]);
const currentIndex = ref(0);

const currentItem = computed(() => items.value[currentIndex.value] || null);

const normalizeItems = (mediaItems: PreviewMediaItem[]) => {
  return mediaItems.filter((item) => Boolean(item.url));
};

export function useMediaPreview() {
  const openMediaPreview = (mediaItems: PreviewMediaItem[], startIndex = 0) => {
    const normalized = normalizeItems(mediaItems);
    if (normalized.length === 0) return;
    items.value = normalized;
    currentIndex.value = Math.min(Math.max(startIndex, 0), normalized.length - 1);
    visible.value = true;
  };

  const closeMediaPreview = () => {
    visible.value = false;
  };

  const showPrevious = () => {
    if (items.value.length <= 1) return;
    currentIndex.value = currentIndex.value === 0 ? items.value.length - 1 : currentIndex.value - 1;
  };

  const showNext = () => {
    if (items.value.length <= 1) return;
    currentIndex.value = currentIndex.value === items.value.length - 1 ? 0 : currentIndex.value + 1;
  };

  return {
    visible,
    items,
    currentIndex,
    currentItem,
    openMediaPreview,
    closeMediaPreview,
    showPrevious,
    showNext
  };
}
