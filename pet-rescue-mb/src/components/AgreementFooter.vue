<script setup lang="ts">
import { Check } from 'lucide-vue-next';

defineProps<{
  modelValue: boolean;
}>();

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
}>();
</script>

<template>
  <footer class="py-10">
    <div class="flex flex-col items-center gap-4">
      <label class="flex items-center gap-2 cursor-pointer group p-2">
        <div 
          @click="emit('update:modelValue', !modelValue)"
          class="w-5 h-5 rounded-full border border-stone-300 flex items-center justify-center transition-all"
          :class="modelValue ? 'bg-[#94492c] border-[#94492c]' : 'bg-white'"
        >
          <Check v-if="modelValue" class="w-3 h-3 text-white" />
        </div>
        <span class="text-[12px] text-stone-400">
          我已阅读并同意<span class="text-[#54433d] font-medium">用户协议</span>和<span class="text-[#54433d] font-medium">隐私政策</span>
        </span>
      </label>
    </div>
  </footer>
</template>
