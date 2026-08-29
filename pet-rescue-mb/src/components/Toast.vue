<script setup lang="ts">
import { useToast } from '../composables/useToast';
import { CheckCircle2, AlertCircle, Info, AlertTriangle } from 'lucide-vue-next';

const { visible, message, type } = useToast();

const icons = {
  success: CheckCircle2,
  error: AlertCircle,
  info: Info,
  warning: AlertTriangle
};

const colors = {
  success: 'bg-[#56642b] text-white',
  error: 'bg-red-500 text-white',
  info: 'bg-[#94492c] text-white',
  warning: 'bg-amber-500 text-white'
};
</script>

<template>
  <transition name="toast">
    <div 
      v-if="visible" 
      class="fixed top-10 left-1/2 z-[1000] flex max-w-[calc(100vw-2rem)] -translate-x-1/2 items-center gap-3 rounded-full px-6 py-3 shadow-2xl backdrop-blur-md transition-all duration-300"
      :class="colors[type]"
    >
      <component :is="icons[type]" class="w-5 h-5" />
      <span class="truncate text-sm font-bold">{{ message }}</span>
    </div>
  </transition>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.4s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}

.toast-enter-from {
  opacity: 0;
  transform: translate(-50%, -40px) scale(0.8);
}

.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, -20px) scale(0.9);
}
</style>
