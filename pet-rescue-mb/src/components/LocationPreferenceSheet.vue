<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { LocateFixed, MapPin, Navigation, X } from 'lucide-vue-next';
import { chinaRegions } from '@/constants/regions';
import { useLocationPreference } from '@/composables/useLocationPreference';

const props = withDefaults(
  defineProps<{
    modelValue: boolean;
    title?: string;
  }>(),
  {
    title: '选择浏览位置'
  }
);

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void;
  (event: 'applied'): void;
}>();

const { preference, setNationalLocation, setCityLocation, requestBrowserLocation } = useLocationPreference();

const activeProvince = ref(chinaRegions[0]?.name || '');
const selectedCity = ref('');
const locating = ref(false);
const locationError = ref('');

const activeRegion = computed(() => {
  return chinaRegions.find((item) => item.name === activeProvince.value) || chinaRegions[0] || null;
});

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) return;
    locationError.value = '';
    if (preference.value.mode === 'city' && preference.value.city) {
      const region = chinaRegions.find((item) => item.cities.some((city) => city.name === preference.value.city));
      activeProvince.value = region?.name || chinaRegions[0]?.name || '';
      selectedCity.value = preference.value.city;
    }
  }
);

const close = () => {
  emit('update:modelValue', false);
};

const applyNational = () => {
  setNationalLocation();
  emit('applied');
  close();
};

const applyCity = (city: string) => {
  selectedCity.value = city;
  setCityLocation(city);
  emit('applied');
  close();
};

const applyBrowserLocation = async () => {
  try {
    locating.value = true;
    locationError.value = '';
    await requestBrowserLocation();
    emit('applied');
    close();
  } catch (error) {
    locationError.value = error instanceof Error ? error.message : '定位失败，请稍后重试';
  } finally {
    locating.value = false;
  }
};
</script>

<template>
  <div v-if="modelValue" class="fixed inset-0 z-[120] flex items-end justify-center bg-black/45" @click.self="close">
    <section class="flex max-h-[86vh] w-full max-w-md flex-col rounded-t-3xl bg-white px-5 pb-[calc(env(safe-area-inset-bottom)+20px)] pt-4">
      <div class="mb-4 flex items-center justify-between">
        <div>
          <h2 class="text-[18px] font-extrabold text-[#1c1c19]">{{ title }}</h2>
          <p class="mt-1 text-xs text-stone-400">位置只用于本次浏览和推荐排序，不会写入个人资料。</p>
        </div>
        <button type="button" class="flex h-9 w-9 items-center justify-center rounded-full bg-stone-100" @click="close">
          <X class="h-4 w-4" />
        </button>
      </div>

      <div class="grid grid-cols-2 gap-3">
        <button type="button" class="location-action" @click="applyNational">
          <MapPin class="h-4 w-4 text-[#94492c]" />
          <span>查看全国</span>
        </button>
        <button type="button" class="location-action" :disabled="locating" @click="applyBrowserLocation">
          <LocateFixed v-if="!locating" class="h-4 w-4 text-[#94492c]" />
          <Navigation v-else class="h-4 w-4 animate-pulse text-[#94492c]" />
          <span>{{ locating ? '定位中' : '使用定位' }}</span>
        </button>
      </div>
      <p v-if="locationError" class="mt-3 rounded-2xl bg-red-50 px-3 py-2 text-xs font-medium text-red-500">
        {{ locationError }}
      </p>

      <div class="mt-5 min-h-0 flex-1 overflow-hidden rounded-2xl border border-stone-100">
        <div class="grid h-[48vh] grid-cols-[7.5rem_minmax(0,1fr)] bg-stone-50">
          <div class="overflow-y-auto border-r border-stone-100">
            <button
              v-for="region in chinaRegions"
              :key="region.code"
              type="button"
              class="block w-full px-3 py-3 text-left text-[13px] font-bold"
              :class="activeProvince === region.name ? 'bg-white text-[#94492c]' : 'text-stone-500'"
              @click="activeProvince = region.name"
            >
              {{ region.name }}
            </button>
          </div>
          <div class="overflow-y-auto bg-white p-2">
            <button
              v-for="city in activeRegion?.cities || []"
              :key="city.code"
              type="button"
              class="mb-2 flex h-10 w-full items-center justify-between rounded-xl px-3 text-left text-[13px] font-bold"
              :class="selectedCity === city.name ? 'bg-[#94492c]/10 text-[#94492c]' : 'bg-stone-50 text-stone-600'"
              @click="applyCity(city.name)"
            >
              <span>{{ city.name }}</span>
              <span v-if="selectedCity === city.name" class="h-2 w-2 rounded-full bg-[#94492c]"></span>
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.location-action {
  display: flex;
  height: 44px;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border-radius: 16px;
  background: #fafaf9;
  color: #1c1c19;
  font-size: 13px;
  font-weight: 800;
}

.location-action:disabled {
  opacity: 0.6;
}
</style>
