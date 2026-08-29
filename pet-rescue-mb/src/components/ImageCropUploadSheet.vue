<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue';
import { Camera, ImagePlus, Loader2, Minus, Plus, X } from 'lucide-vue-next';
import { uploadFileApi, type FileUploadResult, type UploadModule } from '@/api/file';
import { useToast } from '@/composables/useToast';

const props = withDefaults(defineProps<{
  open: boolean;
  module?: UploadModule;
  title?: string;
  description?: string;
  aspectRatio?: number;
  cropShape?: 'circle' | 'rect';
  outputWidth?: number;
  outputHeight?: number;
  maxSourceSizeMb?: number;
  allowedTypes?: string[];
}>(), {
  module: 'USER_AVATAR',
  title: '调整图片',
  description: '图片将按当前比例裁切后上传',
  aspectRatio: 1,
  cropShape: 'rect',
  outputWidth: 512,
  maxSourceSizeMb: 5,
  allowedTypes: () => ['image/jpeg', 'image/png', 'image/webp']
});

const emit = defineEmits<{
  'update:open': [value: boolean];
  uploaded: [value: FileUploadResult];
}>();

const { showToast } = useToast();

const galleryInputRef = ref<HTMLInputElement | null>(null);
const cameraInputRef = ref<HTMLInputElement | null>(null);
const cropFrameRef = ref<HTMLElement | null>(null);
const imageRef = ref<HTMLImageElement | null>(null);

const imageUrl = ref('');
const fileName = ref('');
const naturalWidth = ref(0);
const naturalHeight = ref(0);
const frameWidth = ref(0);
const frameHeight = ref(0);
const baseWidth = ref(0);
const baseHeight = ref(0);
const zoom = ref(1);
const offsetX = ref(0);
const offsetY = ref(0);
const isDragging = ref(false);
const dragStart = ref({ x: 0, y: 0, offsetX: 0, offsetY: 0 });
const uploading = ref(false);

const accept = computed(() => props.allowedTypes.join(','));
const outputHeight = computed(() => props.outputHeight || Math.round(props.outputWidth / props.aspectRatio));
const cropFrameClass = computed(() => props.cropShape === 'circle' ? 'rounded-full' : 'rounded-2xl');
const cropFrameStyle = computed(() => ({ aspectRatio: String(props.aspectRatio) }));

const imageStyle = computed(() => ({
  width: `${baseWidth.value * zoom.value}px`,
  height: `${baseHeight.value * zoom.value}px`,
  transform: `translate(-50%, -50%) translate(${offsetX.value}px, ${offsetY.value}px)`
}));

watch(() => props.open, async (open) => {
  if (open) {
    await nextTick();
    measureFrame();
  }
});

const close = () => {
  if (uploading.value) return;
  emit('update:open', false);
  resetState();
};

const chooseGallery = () => {
  galleryInputRef.value?.click();
};

const chooseCamera = () => {
  cameraInputRef.value?.click();
};

const onFilePicked = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;

  if (!props.allowedTypes.includes(file.type)) {
    showToast({ message: '请选择 JPG、PNG 或 WebP 图片', type: 'error' });
    return;
  }
  if (file.size > props.maxSourceSizeMb * 1024 * 1024) {
    showToast({ message: `图片不能超过 ${props.maxSourceSizeMb}MB`, type: 'error' });
    return;
  }

  revokeImageUrl();
  imageUrl.value = URL.createObjectURL(file);
  fileName.value = file.name;
  await nextTick();
};

const onImageLoad = async () => {
  const image = imageRef.value;
  if (!image) return;
  naturalWidth.value = image.naturalWidth;
  naturalHeight.value = image.naturalHeight;
  await nextTick();
  resetCrop();
};

const measureFrame = () => {
  const frame = cropFrameRef.value;
  if (!frame) return;
  const rect = frame.getBoundingClientRect();
  frameWidth.value = rect.width;
  frameHeight.value = rect.height;
};

const resetCrop = () => {
  measureFrame();
  if (!frameWidth.value || !frameHeight.value || !naturalWidth.value || !naturalHeight.value) return;
  const baseScale = Math.max(frameWidth.value / naturalWidth.value, frameHeight.value / naturalHeight.value);
  baseWidth.value = naturalWidth.value * baseScale;
  baseHeight.value = naturalHeight.value * baseScale;
  zoom.value = 1;
  offsetX.value = 0;
  offsetY.value = 0;
};

const constrainOffset = () => {
  const renderedWidth = baseWidth.value * zoom.value;
  const renderedHeight = baseHeight.value * zoom.value;
  const maxX = Math.max(0, (renderedWidth - frameWidth.value) / 2);
  const maxY = Math.max(0, (renderedHeight - frameHeight.value) / 2);
  offsetX.value = Math.min(maxX, Math.max(-maxX, offsetX.value));
  offsetY.value = Math.min(maxY, Math.max(-maxY, offsetY.value));
};

const onZoomInput = () => {
  constrainOffset();
};

const onPointerDown = (event: PointerEvent) => {
  if (!imageUrl.value) return;
  isDragging.value = true;
  dragStart.value = {
    x: event.clientX,
    y: event.clientY,
    offsetX: offsetX.value,
    offsetY: offsetY.value
  };
  (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
};

const onPointerMove = (event: PointerEvent) => {
  if (!isDragging.value) return;
  offsetX.value = dragStart.value.offsetX + event.clientX - dragStart.value.x;
  offsetY.value = dragStart.value.offsetY + event.clientY - dragStart.value.y;
  constrainOffset();
};

const onPointerEnd = (event: PointerEvent) => {
  isDragging.value = false;
  try {
    (event.currentTarget as HTMLElement).releasePointerCapture(event.pointerId);
  } catch {
    // Pointer may already be released by the browser.
  }
};

const cropToBlob = async () => {
  const image = imageRef.value;
  if (!image || !frameWidth.value || !frameHeight.value) {
    throw new Error('请先选择图片');
  }

  const canvas = document.createElement('canvas');
  canvas.width = props.outputWidth;
  canvas.height = outputHeight.value;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('当前浏览器不支持图片裁切');
  }

  const renderedWidth = baseWidth.value * zoom.value;
  const renderedHeight = baseHeight.value * zoom.value;
  const scale = renderedWidth / naturalWidth.value;
  const imageLeft = frameWidth.value / 2 - renderedWidth / 2 + offsetX.value;
  const imageTop = frameHeight.value / 2 - renderedHeight / 2 + offsetY.value;
  const sourceX = Math.max(0, (0 - imageLeft) / scale);
  const sourceY = Math.max(0, (0 - imageTop) / scale);
  const sourceWidth = Math.min(naturalWidth.value - sourceX, frameWidth.value / scale);
  const sourceHeight = Math.min(naturalHeight.value - sourceY, frameHeight.value / scale);

  ctx.fillStyle = '#ffffff';
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.drawImage(image, sourceX, sourceY, sourceWidth, sourceHeight, 0, 0, canvas.width, canvas.height);

  return new Promise<Blob>((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (!blob) {
        reject(new Error('图片裁切失败'));
        return;
      }
      resolve(blob);
    }, 'image/jpeg', 0.9);
  });
};

const uploadCropped = async () => {
  if (uploading.value) return;
  if (!imageUrl.value) {
    showToast({ message: '请先选择图片', type: 'info' });
    return;
  }

  uploading.value = true;
  try {
    const blob = await cropToBlob();
    const filename = safeOutputName(fileName.value);
    const res = await uploadFileApi(blob, props.module, filename);
    if (res.code === 0 && res.data) {
      emit('uploaded', res.data);
      showToast({ message: '图片上传成功', type: 'success' });
      emit('update:open', false);
      resetState();
      return;
    }
    showToast({ message: res.msg || '图片上传失败', type: 'error' });
  } catch (error) {
    showToast({ message: error instanceof Error ? error.message : '图片上传失败', type: 'error' });
  } finally {
    uploading.value = false;
  }
};

const safeOutputName = (name: string) => {
  const base = name.replace(/\.[^.]+$/, '').replace(/[^\w-]+/g, '-').replace(/^-+|-+$/g, '') || 'image';
  return `${base}-crop.jpg`;
};

const resetState = () => {
  revokeImageUrl();
  fileName.value = '';
  naturalWidth.value = 0;
  naturalHeight.value = 0;
  baseWidth.value = 0;
  baseHeight.value = 0;
  zoom.value = 1;
  offsetX.value = 0;
  offsetY.value = 0;
};

const revokeImageUrl = () => {
  if (imageUrl.value) {
    URL.revokeObjectURL(imageUrl.value);
    imageUrl.value = '';
  }
};

onBeforeUnmount(() => {
  revokeImageUrl();
});
</script>

<template>
  <Teleport to="body">
    <transition name="fade">
      <div v-if="open" class="fixed inset-0 z-[100] bg-black/45 backdrop-blur-[2px]" @click.self="close"></div>
    </transition>

    <transition name="sheet">
      <section
        v-if="open"
        class="fixed inset-x-0 bottom-0 z-[101] max-h-[94vh] rounded-t-[28px] bg-[#fbfaf8] shadow-[0_-20px_50px_rgba(28,28,25,0.18)] pb-[max(1rem,env(safe-area-inset-bottom))] text-[#1c1c19]"
        role="dialog"
        aria-modal="true"
      >
        <div class="mx-auto mt-2 h-1.5 w-12 rounded-full bg-stone-300"></div>
        <header class="flex items-start justify-between gap-4 px-5 pb-3 pt-4">
          <div>
            <h2 class="text-[18px] font-bold">{{ title }}</h2>
            <p class="mt-1 text-[12px] leading-5 text-stone-500">{{ description }}</p>
          </div>
          <button class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm active:scale-95" @click="close">
            <X class="h-5 w-5" />
          </button>
        </header>

        <div class="px-5">
          <input ref="galleryInputRef" class="hidden" type="file" :accept="accept" @change="onFilePicked">
          <input ref="cameraInputRef" class="hidden" type="file" :accept="accept" capture="environment" @change="onFilePicked">

          <div
            ref="cropFrameRef"
            :class="['relative mx-auto w-full max-w-[19rem] overflow-hidden bg-stone-100 shadow-inner touch-none', cropFrameClass]"
            :style="cropFrameStyle"
            @pointerdown="onPointerDown"
            @pointermove="onPointerMove"
            @pointerup="onPointerEnd"
            @pointercancel="onPointerEnd"
          >
            <img
              v-if="imageUrl"
              ref="imageRef"
              :src="imageUrl"
              class="absolute left-1/2 top-1/2 max-w-none select-none will-change-transform"
              :style="imageStyle"
              draggable="false"
              @load="onImageLoad"
            >
            <div v-else class="absolute inset-0 flex flex-col items-center justify-center gap-3 text-stone-400">
              <ImagePlus class="h-9 w-9" />
              <span class="text-[13px] font-medium">选择一张清晰正面照片</span>
            </div>
            <div :class="['pointer-events-none absolute inset-0 ring-1 ring-black/10', cropFrameClass]"></div>
          </div>

          <div class="mt-4 flex gap-3">
            <button class="flex h-11 flex-1 items-center justify-center gap-2 rounded-xl bg-white text-[14px] font-bold text-stone-700 shadow-sm active:scale-[0.98]" @click="chooseGallery">
              <ImagePlus class="h-4 w-4" />
              相册
            </button>
            <button class="flex h-11 flex-1 items-center justify-center gap-2 rounded-xl bg-white text-[14px] font-bold text-stone-700 shadow-sm active:scale-[0.98]" @click="chooseCamera">
              <Camera class="h-4 w-4" />
              拍照
            </button>
          </div>

          <div class="mt-4 rounded-2xl bg-white p-4 shadow-sm">
            <div class="mb-3 flex items-center justify-between text-[12px] font-medium text-stone-500">
              <span>缩放</span>
              <span>最大 {{ maxSourceSizeMb }}MB</span>
            </div>
            <div class="flex items-center gap-3">
              <Minus class="h-4 w-4 text-stone-400" />
              <input
                v-model.number="zoom"
                class="accent-[#94492c]"
                type="range"
                min="1"
                max="3"
                step="0.01"
                :disabled="!imageUrl"
                @input="onZoomInput"
              >
              <Plus class="h-4 w-4 text-stone-400" />
            </div>
          </div>

          <button
            class="mt-4 flex h-12 w-full items-center justify-center gap-2 rounded-2xl bg-[#94492c] text-[15px] font-bold text-white shadow-[0_10px_25px_rgba(148,73,44,0.24)] disabled:bg-stone-300 disabled:shadow-none active:scale-[0.99]"
            :disabled="uploading || !imageUrl"
            @click="uploadCropped"
          >
            <Loader2 v-if="uploading" class="h-4 w-4 animate-spin" />
            <span>{{ uploading ? '上传中' : '使用这张图片' }}</span>
          </button>
        </div>
      </section>
    </transition>
  </Teleport>
</template>

<style scoped>
input[type='range'] {
  width: 100%;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.sheet-enter-active,
.sheet-leave-active {
  transition: transform 0.22s ease, opacity 0.22s ease;
}

.sheet-enter-from,
.sheet-leave-to {
  opacity: 0;
  transform: translateY(1.5rem);
}
</style>
