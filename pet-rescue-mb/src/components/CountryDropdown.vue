<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue';
import { ChevronDown, Mail, Search } from 'lucide-vue-next';
import { countries } from '../constants/countries';

const props = defineProps<{
  loginType: 'phone' | 'email';
  isOpen: boolean;
}>();

const emit = defineEmits<{
  (e: 'toggle'): void;
  (e: 'close'): void;
  (e: 'select-email'): void;
  (e: 'select-country', code: string): void;
}>();

const dropdownRef = ref<HTMLElement | null>(null);
const searchKeyword = ref('');

const filteredCountries = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase();
  if (!keyword) return countries;
  return countries.filter((country) => {
    return country.name.toLowerCase().includes(keyword)
      || country.code.includes(keyword)
      || country.iso2.toLowerCase().includes(keyword);
  });
});

watch(
  () => props.isOpen,
  (open) => {
    if (!open) searchKeyword.value = '';
  }
);

const handleClickOutside = (event: MouseEvent) => {
  if (dropdownRef.value && !dropdownRef.value.contains(event.target as Node)) {
    emit('close');
  }
};

onMounted(() => {
  document.addEventListener('click', handleClickOutside);
});

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside);
});
</script>

<template>
  <div ref="dropdownRef" class="relative">
    <button
      @click.stop="emit('toggle')"
      type="button"
      class="flex-shrink-0 flex items-center justify-center gap-1 text-[12px] font-bold text-[#94492c] ml-2 bg-[#94492c]/5 rounded-full hover:bg-[#94492c]/10 transition-colors h-10 w-[90px] active:scale-95"
    >
      <span>{{ loginType === 'phone' ? '手机号' : '邮箱' }}</span>
      <ChevronDown class="w-3.5 h-3.5 transition-transform duration-200" :class="{ 'rotate-180': isOpen }" />
    </button>

    <transition name="fade">
      <div
        v-if="isOpen"
        class="absolute right-0 top-full mt-2 w-[220px] bg-white rounded-2xl shadow-xl border border-stone-100 py-2 z-50"
      >
        <button
          v-if="loginType === 'phone'"
          @click="emit('select-email')"
          type="button"
          class="w-full px-4 py-3 text-left text-[14px] font-medium text-[#94492c] hover:bg-[#94492c]/5 flex items-center gap-2 border-b border-stone-50"
        >
          <Mail class="w-4 h-4" />
          <span>切换为邮箱</span>
        </button>

        <div class="px-3 py-2">
          <div class="flex h-9 items-center rounded-xl bg-stone-50 px-2.5">
            <Search class="mr-2 h-3.5 w-3.5 shrink-0 text-stone-400" />
            <input
              v-model="searchKeyword"
              type="text"
              class="min-w-0 flex-1 bg-transparent text-[13px] text-[#1c1c19] outline-none placeholder:text-stone-400"
              placeholder="搜索国家或区号"
              @click.stop
            />
          </div>
        </div>

        <div class="max-h-[260px] overflow-y-auto py-1">
          <div v-if="loginType === 'email'" class="px-4 py-2 text-[10px] text-stone-400 font-bold uppercase tracking-wider">
            切换为手机号
          </div>
          <button
            v-for="country in filteredCountries"
            :key="`${country.iso2}-${country.code}`"
            @click="emit('select-country', country.code)"
            type="button"
            class="w-full px-4 py-3 text-left text-[14px] text-[#1c1c19] hover:bg-[#f8f9fa] flex items-center justify-between active:bg-stone-100"
          >
            <span>{{ country.name }}</span>
            <span class="text-stone-400 text-[12px]">{{ country.code }}</span>
          </button>
          <div v-if="!filteredCountries.length" class="px-4 py-8 text-center text-[13px] text-stone-400">
            没有匹配的国家或区号
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
