<script setup lang="ts">
import { computed, onBeforeUnmount, watch } from 'vue';
import { ChevronLeft, ChevronRight, Image as ImageIcon, PlayCircle, X } from 'lucide-vue-next';
import { useMediaPreview } from '@/composables/useMediaPreview';

const { visible, items, currentIndex, currentItem, closeMediaPreview, showPrevious, showNext } = useMediaPreview();

const counterText = computed(() => {
  if (items.value.length === 0) return '';
  return `${currentIndex.value + 1}/${items.value.length}`;
});

let touchStartX = 0;

const onKeydown = (event: KeyboardEvent) => {
  if (!visible.value) return;
  if (event.key === 'Escape') closeMediaPreview();
  if (event.key === 'ArrowLeft') showPrevious();
  if (event.key === 'ArrowRight') showNext();
};

const onTouchStart = (event: TouchEvent) => {
  touchStartX = event.touches[0]?.clientX || 0;
};

const onTouchEnd = (event: TouchEvent) => {
  const touchEndX = event.changedTouches[0]?.clientX || 0;
  const deltaX = touchEndX - touchStartX;
  if (Math.abs(deltaX) < 48) return;
  if (deltaX > 0) {
    showPrevious();
  } else {
    showNext();
  }
};

watch(visible, (isVisible) => {
  document.body.style.overflow = isVisible ? 'hidden' : '';
  if (isVisible) {
    window.addEventListener('keydown', onKeydown);
  } else {
    window.removeEventListener('keydown', onKeydown);
  }
});

onBeforeUnmount(() => {
  document.body.style.overflow = '';
  window.removeEventListener('keydown', onKeydown);
});
</script>

<template>
  <Teleport to="body">
    <Transition name="media-preview-fade">
      <div
        v-if="visible && currentItem"
        class="fixed inset-0 z-[1000] bg-black text-white"
        role="dialog"
        aria-modal="true"
        @touchstart.passive="onTouchStart"
        @touchend.passive="onTouchEnd"
      >
        <div class="absolute left-0 right-0 top-0 z-10 flex items-center justify-between px-4 pt-[calc(env(safe-area-inset-top)+12px)]">
          <button
            type="button"
            class="flex h-10 w-10 items-center justify-center rounded-full bg-white/12 backdrop-blur active:scale-95"
            aria-label="关闭预览"
            @click="closeMediaPreview"
          >
            <X class="h-5 w-5" />
          </button>
          <div class="min-w-0 rounded-full bg-white/12 px-3 py-1.5 text-xs font-bold backdrop-blur">
            {{ counterText }}
          </div>
        </div>

        <div class="flex h-full w-full items-center justify-center px-0 py-[calc(env(safe-area-inset-top)+64px)]">
          <img
            v-if="currentItem.type === 'image'"
            :key="currentItem.url"
            :src="currentItem.url"
            :alt="currentItem.title || '媒体预览'"
            class="max-h-full max-w-full object-contain"
          />
          <video
            v-else
            :key="currentItem.url"
            :src="currentItem.url"
            :poster="currentItem.poster || undefined"
            class="max-h-full max-w-full bg-black object-contain"
            controls
            playsinline
            preload="metadata"
          ></video>
        </div>

        <div v-if="items.length > 1" class="pointer-events-none absolute inset-y-0 left-0 right-0 flex items-center justify-between px-2">
          <button
            type="button"
            class="pointer-events-auto flex h-11 w-11 items-center justify-center rounded-full bg-white/12 backdrop-blur active:scale-95"
            aria-label="上一张"
            @click="showPrevious"
          >
            <ChevronLeft class="h-6 w-6" />
          </button>
          <button
            type="button"
            class="pointer-events-auto flex h-11 w-11 items-center justify-center rounded-full bg-white/12 backdrop-blur active:scale-95"
            aria-label="下一张"
            @click="showNext"
          >
            <ChevronRight class="h-6 w-6" />
          </button>
        </div>

        <div class="absolute bottom-0 left-0 right-0 px-4 pb-[calc(env(safe-area-inset-bottom)+16px)]">
          <div v-if="currentItem.title" class="mx-auto max-w-md truncate rounded-full bg-white/12 px-3 py-2 text-center text-xs text-white/85 backdrop-blur">
            {{ currentItem.title }}
          </div>
          <div v-else class="mx-auto flex max-w-md items-center justify-center gap-1.5 text-xs text-white/55">
            <PlayCircle v-if="currentItem.type === 'video'" class="h-3.5 w-3.5" />
            <ImageIcon v-else class="h-3.5 w-3.5" />
            左右滑动切换
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.media-preview-fade-enter-active,
.media-preview-fade-leave-active {
  transition: opacity 0.18s ease;
}

.media-preview-fade-enter-from,
.media-preview-fade-leave-to {
  opacity: 0;
}
</style>
