<script setup lang="ts">
import { computed, onActivated, onDeactivated, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  CheckCircle2,
  ChevronDown,
  Clock,
  ListFilter,
  MapPin,
  Navigation,
  PawPrint,
  ThumbsDown,
  Volume2,
  X
} from 'lucide-vue-next';
import { getAnimalsPageApi, getRecommendedAnimalsPageApi, recordAnimalInteractionApi } from '@/api/animal';
import LocationPreferenceSheet from '@/components/LocationPreferenceSheet.vue';
import { useLocationPreference } from '@/composables/useLocationPreference';
import { useUserStore } from '@/stores/user';
import type { AppAnimal, AppAnimalPage, AppRecommendedAnimal, AppRecommendedAnimalPage } from '@/types/animal';

const router = useRouter();
const userStore = useUserStore();
const { locationLabel, locationParams } = useLocationPreference();

defineOptions({ name: 'HomeView' });

const announcement = '近期救助站可领养动物持续更新，欢迎先了解性格和照护要求，再做一个认真温柔的决定。';
const tabs = ['推荐', '全部', '猫咪', '狗狗', '其他'] as const;
const activeTab = ref<(typeof tabs)[number]>(userStore.isLoggedIn ? '推荐' : '全部');
const loading = ref(false);
const loadingMore = ref(false);
const loadError = ref('');
const pageNo = ref(1);
const pageSize = 10;
const hasMore = ref(true);
const animals = ref<AppAnimal[]>([]);
const showLocationSheet = ref(false);
const showFilterSheet = ref(false);

type AnimalFilterState = {
  gender: string;
  size: string;
  sterilized: string;
  vaccinationStatus: string;
  ageRange: string;
};

const emptyFilters = (): AnimalFilterState => ({
  gender: '',
  size: '',
  sterilized: '',
  vaccinationStatus: '',
  ageRange: ''
});

const appliedFilters = ref<AnimalFilterState>(emptyFilters());
const draftFilters = ref<AnimalFilterState>(emptyFilters());

const genderOptions = [
  { label: '不限', value: '' },
  { label: '男孩', value: 'M' },
  { label: '女孩', value: 'F' }
];

const sizeOptions = [
  { label: '不限', value: '' },
  { label: '小型', value: '小' },
  { label: '中型', value: '中' },
  { label: '大型', value: '大' }
];

const sterilizedOptions = [
  { label: '不限', value: '' },
  { label: '已绝育', value: '1' },
  { label: '未绝育', value: '0' }
];

const vaccinationOptions = [
  { label: '不限', value: '' },
  { label: '疫苗齐全', value: '疫苗齐全' },
  { label: '基础疫苗', value: '已接种基础疫苗' },
  { label: '猫三联', value: '猫三联已完成' },
  { label: '狂犬+四联', value: '狂犬+四联已完成' },
  { label: '待补打', value: '待补打' }
];

const ageOptions = [
  { label: '不限', value: '' },
  { label: '6个月内', value: '0-6' },
  { label: '6-12个月', value: '6-12' },
  { label: '1-3岁', value: '12-36' },
  { label: '3岁以上', value: '36-' }
];

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=400&q=80';

const banners = ref([
  {
    id: 1,
    title: '带它回家',
    subtitle: '领养代替购买，让每一次相遇都有新的生活开始。',
    image: 'https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?auto=format&fit=crop&w=800&q=80',
    tags: ['浏览宠物', '了解流程'],
    tab: '全部' as const
  },
  {
    id: 2,
    title: '公益活动',
    subtitle: '查看机构发布的公益活动，报名参与线下救助与宣传。',
    image: 'https://images.unsplash.com/photo-1548199973-03cce0bbc87b?auto=format&fit=crop&w=800&q=80',
    tags: ['活动报名', '志愿服务'],
    route: { name: 'community', query: { tab: 'events' } }
  },
  {
    id: 3,
    title: '救助捐助',
    subtitle: '了解机构救助项目进展，按需支持正在筹款的项目。',
    image: 'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=800&q=80',
    tags: ['捐助项目', '项目进展'],
    route: { name: 'community', query: { tab: 'donations' } }
  }
]);

const bannerContainer = ref<HTMLDivElement | null>(null);
let autoScrollTimer: ReturnType<typeof setInterval> | null = null;
let currentBannerIndex = 0;

const speciesParam = computed(() => {
  if (activeTab.value === '推荐') return undefined;
  if (activeTab.value === '猫咪') return '猫';
  if (activeTab.value === '狗狗') return '狗';
  if (activeTab.value === '其他') return '其他';
  return undefined;
});

const activeFilterCount = computed(() => {
  return Object.values(appliedFilters.value).filter(Boolean).length;
});

const appliedFilterTags = computed(() => {
  const filters = appliedFilters.value;
  return [
    findOptionLabel(genderOptions, filters.gender),
    findOptionLabel(sizeOptions, filters.size),
    findOptionLabel(sterilizedOptions, filters.sterilized),
    findOptionLabel(vaccinationOptions, filters.vaccinationStatus),
    findOptionLabel(ageOptions, filters.ageRange)
  ].filter(Boolean);
});

const startAutoScroll = () => {
  if (banners.value.length <= 1) return;
  stopAutoScroll();
  autoScrollTimer = setInterval(() => {
    if (!bannerContainer.value) return;
    const items = bannerContainer.value.children;
    if (!items.length) return;
    currentBannerIndex = (currentBannerIndex + 1) % items.length;
    const targetItem = items[currentBannerIndex] as HTMLElement;
    bannerContainer.value.scrollTo({ left: targetItem.offsetLeft - 16, behavior: 'smooth' });
  }, 3500);
};

const stopAutoScroll = () => {
  if (autoScrollTimer) {
    clearInterval(autoScrollTimer);
    autoScrollTimer = null;
  }
};

const loadAnimals = async (reset = true) => {
  if ((loading.value || loadingMore.value) && !reset) return;
  try {
    loadError.value = '';
    if (reset) {
      pageNo.value = 1;
      hasMore.value = true;
      loading.value = true;
    } else {
      loadingMore.value = true;
    }
    if (activeTab.value === '推荐') {
      if (!userStore.isLoggedIn) {
        animals.value = [];
        hasMore.value = false;
        return;
      }
      const res = await getRecommendedAnimalsPageApi({
        pageNo: pageNo.value,
        pageSize,
        ...locationParams.value
      });
      if (res.code === 0 && res.data) {
        const page = res.data as AppRecommendedAnimalPage;
        const records = (page.records || []).map(toRecommendedAnimalCard);
        animals.value = reset ? records : animals.value.concat(records);
        hasMore.value = animals.value.length < page.total;
        if (hasMore.value) {
          pageNo.value += 1;
        }
      }
      return;
    }

    const res = await getAnimalsPageApi({
      pageNo: pageNo.value,
      pageSize,
      species: speciesParam.value,
      gender: appliedFilters.value.gender || undefined,
      size: appliedFilters.value.size || undefined,
      sterilized: appliedFilters.value.sterilized === '' ? undefined : Number(appliedFilters.value.sterilized),
      vaccinationStatus: appliedFilters.value.vaccinationStatus || undefined,
      ...ageRangeParams(appliedFilters.value.ageRange),
      ...locationParams.value
    });
    if (res.code === 0 && res.data) {
      const page = res.data as AppAnimalPage;
      const records = page.records || [];
      animals.value = reset ? records : animals.value.concat(records);
      hasMore.value = animals.value.length < page.total;
      if (hasMore.value) {
        pageNo.value += 1;
      }
    }
  } catch {
    loadError.value = '读取可领养动物失败，请稍后重试';
  } finally {
    loading.value = false;
    loadingMore.value = false;
  }
};

const loadMore = () => {
  if (hasMore.value) {
    loadAnimals(false);
  }
};

const refreshRecommendations = () => {
  if (activeTab.value !== '推荐' || !userStore.isLoggedIn) return;
  pageNo.value = 1;
  getRecommendedAnimalsPageApi({ pageNo: 1, pageSize, refresh: true, ...locationParams.value })
    .then((res) => {
      if (res.code === 0 && res.data) {
        const page = res.data as AppRecommendedAnimalPage;
        animals.value = (page.records || []).map(toRecommendedAnimalCard);
        hasMore.value = animals.value.length < page.total;
        if (hasMore.value) {
          pageNo.value = 2;
        }
      }
    })
    .catch(() => {
      loadError.value = '刷新推荐失败，请稍后重试';
    });
};

const skipRecommendation = async (animal: AppAnimal) => {
  if (!userStore.isLoggedIn || activeTab.value !== '推荐') return;
  animals.value = animals.value.filter((item) => item.id !== animal.id);
  try {
    await recordAnimalInteractionApi(animal.id, 'skip');
  } catch {
    loadError.value = '记录不感兴趣失败，请稍后重试';
  }
};

const openLocationSheet = () => {
  showLocationSheet.value = true;
};

const openFilterSheet = () => {
  draftFilters.value = { ...appliedFilters.value };
  showFilterSheet.value = true;
};

const closeFilterSheet = () => {
  showFilterSheet.value = false;
};

const setDraftFilter = (key: keyof AnimalFilterState, value: string) => {
  draftFilters.value = {
    ...draftFilters.value,
    [key]: value
  };
};

const resetDraftFilters = () => {
  draftFilters.value = emptyFilters();
};

const applyFilters = () => {
  appliedFilters.value = { ...draftFilters.value };
  showFilterSheet.value = false;
  // 推荐列表来自缓存算法结果，细分筛选切换到普通分页，避免前端做“假筛选”。
  if (activeTab.value === '推荐') {
    activeTab.value = '全部';
    return;
  }
  loadAnimals(true);
};

const clearAppliedFilters = () => {
  appliedFilters.value = emptyFilters();
  draftFilters.value = emptyFilters();
  loadAnimals(true);
};

const openDetail = (animal: AppAnimal) => {
  router.push({ name: 'animalDetail', params: { id: animal.id } });
};

const openBanner = (banner: (typeof banners.value)[number]) => {
  stopAutoScroll();
  if ('route' in banner && banner.route) {
    router.push(banner.route);
    return;
  }
  if ('tab' in banner && banner.tab) {
    activeTab.value = banner.tab;
    loadAnimals(true);
    window.scrollTo({ top: 360, behavior: 'smooth' });
  }
};

const toRecommendedAnimalCard = (animal: AppRecommendedAnimal): AppAnimal => ({
  id: animal.animalId,
  name: animal.name,
  species: animal.species,
  breed: animal.breed,
  gender: animal.gender,
  birthDate: null,
  ageText: animal.ageText,
  color: null,
  weightKg: null,
  size: animal.size,
  healthStatus: null,
  sterilized: null,
  vaccinationStatus: null,
  status: animal.status,
  statusText: animal.statusText,
  organizationId: animal.organizationId,
  organizationName: animal.organizationName,
  city: animal.city || null,
  distanceKm: animal.distanceKm,
  coverUrl: animal.coverUrl,
  createdAt: null,
  score: animal.score,
  matchPercent: animal.matchPercent,
  reason: animal.reason,
  tags: animal.tags
});

const genderText = (gender: string | null) => {
  if (gender === 'M') return '男孩';
  if (gender === 'F') return '女孩';
  return '未知';
};

const careTags = (animal: AppAnimal) => {
  return [
    animal.sterilized === 1 ? '已绝育' : '未绝育',
    animal.vaccinationStatus || '疫苗待确认',
    animal.healthStatus || '健康待确认'
  ];
};

const animalLocationText = (animal: AppAnimal) => {
  if (typeof animal.distanceKm === 'number') {
    return `${animal.distanceKm.toFixed(animal.distanceKm < 10 ? 1 : 0)}km`;
  }
  return animal.city || '同城可询';
};

const findOptionLabel = (options: Array<{ label: string; value: string }>, value: string) => {
  if (!value) return '';
  return options.find((option) => option.value === value)?.label || value;
};

const ageRangeParams = (value: string) => {
  if (!value) return {};
  const [min, max] = value.split('-');
  return {
    ageMinMonths: min ? Number(min) : undefined,
    ageMaxMonths: max ? Number(max) : undefined
  };
};

onMounted(() => {
  if (animals.value.length === 0) {
    loadAnimals();
  }
  startAutoScroll();
});

onActivated(startAutoScroll);
onDeactivated(stopAutoScroll);

watch(activeTab, () => {
  loadAnimals(true);
});

watch(
  () => userStore.isLoggedIn,
  (isLoggedIn, wasLoggedIn) => {
    if (isLoggedIn && !wasLoggedIn) {
      if (activeTab.value !== '推荐') {
        activeTab.value = '推荐';
      } else {
        loadAnimals(true);
      }
    }
    if (!isLoggedIn && activeTab.value === '推荐') {
      activeTab.value = '全部';
    }
  }
);
</script>

<template>
  <div class="min-h-screen bg-stone-50 pb-24 font-sans max-w-md mx-auto overflow-x-hidden">
    <header class="bg-white/90 backdrop-blur-md px-4 pt-3 pb-3 sticky top-0 z-40 border-b border-stone-100">
      <div class="grid grid-cols-3 items-center">
        <button
          type="button"
          class="min-w-0 flex items-center text-stone-600 font-medium justify-start active:opacity-70"
          @click="openLocationSheet"
        >
          <MapPin class="w-4 h-4 mr-0.5 text-stone-400" />
          <span class="text-sm truncate">{{ locationLabel }}</span>
          <ChevronDown class="w-4 h-4 ml-0.5 text-stone-400" />
        </button>
        <h1 class="text-lg font-extrabold text-[#1c1c19] text-center tracking-wide whitespace-nowrap">宠物帮领养</h1>
        <div></div>
      </div>
    </header>

    <main class="pt-4 relative z-0">
      <div
        ref="bannerContainer"
        class="flex overflow-x-auto snap-x snap-mandatory hide-scrollbar px-4 gap-4 pb-2 mb-4"
        @touchstart="stopAutoScroll"
        @touchend="startAutoScroll"
      >
        <button
          v-for="banner in banners"
          :key="banner.id"
          type="button"
          class="snap-center shrink-0 w-[92%] sm:w-[85%] rounded-3xl overflow-hidden shadow-md relative h-48 bg-[#1c1c19] flex items-end text-left active:scale-[0.99]"
          @click="openBanner(banner)"
        >
          <img :src="banner.image" class="absolute inset-0 w-full h-full object-cover opacity-75" :alt="banner.title" />
          <div class="absolute inset-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent"></div>

          <div class="relative z-10 w-full p-5 pt-12">
            <h2 class="text-2xl text-white font-black tracking-wide mb-1.5 text-shadow">{{ banner.title }}</h2>
            <p class="text-white/80 text-xs font-medium mb-3 line-clamp-1 w-11/12">{{ banner.subtitle }}</p>
            <div class="flex gap-2">
              <span
                v-for="(tag, index) in banner.tags"
                :key="tag"
                class="text-[10px] px-3 py-1 rounded-lg font-bold backdrop-blur-md"
                :class="index === 0 ? 'bg-[#94492c] text-white shadow-sm' : 'bg-white/20 text-white'"
              >
                {{ tag }}
              </span>
            </div>
          </div>
        </button>
      </div>

      <div class="px-4 mb-6">
        <div class="bg-white rounded-2xl p-3.5 flex items-center border border-stone-100 shadow-sm shadow-stone-100/50">
          <Volume2 class="w-4 h-4 text-[#94492c] mr-2 flex-shrink-0" />
          <p class="text-xs text-stone-600 truncate w-full font-medium">{{ announcement }}</p>
        </div>
      </div>

      <div class="px-4 mb-4 flex justify-between items-end">
        <div class="flex items-center gap-1.5">
          <PawPrint class="w-5 h-5 text-[#94492c]" />
          <h2 class="text-[1.15rem] font-extrabold text-[#1c1c19] tracking-wide relative inline-block leading-none">
            爱心领养区
            <span class="absolute -bottom-1 left-0 right-0 h-1.5 bg-[#94492c]/20 rounded-full -z-10"></span>
          </h2>
        </div>
        <button
          v-if="activeTab === '推荐' && userStore.isLoggedIn"
          type="button"
          class="text-xs font-bold text-[#94492c] bg-[#94492c]/10 px-3 py-1.5 rounded-full active:bg-[#94492c]/15"
          @click="refreshRecommendations"
        >
          刷新推荐
        </button>
      </div>

      <div class="bg-stone-50/95 py-2.5 sticky top-[56px] z-30 mb-3 px-4 backdrop-blur-md">
        <div class="flex items-center justify-between gap-3">
          <div class="hide-scrollbar flex min-w-0 flex-1 gap-6 overflow-x-auto">
            <button
              v-for="tab in tabs"
              :key="tab"
              class="text-[13px] font-bold relative transition-colors duration-300 pb-1 shrink-0"
              :class="activeTab === tab ? 'text-[#1c1c19]' : 'text-stone-400 font-medium'"
              @click="activeTab = tab"
            >
              {{ tab }}
              <div v-if="activeTab === tab" class="absolute bottom-0 left-1/2 -translate-x-1/2 w-4 h-1 bg-[#94492c] rounded-full"></div>
            </button>
          </div>
          <button
            type="button"
            class="relative inline-flex h-9 shrink-0 items-center gap-1.5 rounded-full bg-white px-3 text-xs font-extrabold text-stone-600 shadow-sm shadow-stone-200/70 ring-1 ring-stone-100 active:scale-95"
            @click="openFilterSheet"
          >
            <ListFilter class="h-3.5 w-3.5 text-[#94492c]" />
            筛选
            <span
              v-if="activeFilterCount > 0"
              class="absolute -right-1 -top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-[#94492c] px-1 text-[10px] leading-none text-white"
            >
              {{ activeFilterCount }}
            </span>
          </button>
        </div>

        <div v-if="activeTab !== '推荐' && appliedFilterTags.length" class="mt-2 flex items-center gap-2 overflow-x-auto hide-scrollbar">
          <span
            v-for="tag in appliedFilterTags"
            :key="tag"
            class="shrink-0 rounded-full bg-[#94492c]/10 px-2.5 py-1 text-[11px] font-bold text-[#94492c]"
          >
            {{ tag }}
          </span>
          <button
            type="button"
            class="inline-flex h-6 shrink-0 items-center gap-1 rounded-full bg-stone-100 px-2 text-[11px] font-bold text-stone-500 active:bg-stone-200"
            @click="clearAppliedFilters"
          >
            <X class="h-3 w-3" />
            清除
          </button>
        </div>
      </div>

      <div class="space-y-4 px-4 pb-6">
        <div v-if="loadError" class="bg-white rounded-2xl p-4 border border-red-100 text-center">
          <p class="text-sm text-red-500 font-medium mb-3">{{ loadError }}</p>
          <button type="button" class="text-xs font-bold text-[#94492c] px-4 py-2 rounded-xl bg-[#94492c]/10" @click="loadAnimals(true)">
            重新加载
          </button>
        </div>

        <div v-if="!loading && animals.length === 0" class="bg-white rounded-3xl py-16 px-6 text-center border border-stone-100 text-stone-400">
          <PawPrint class="w-10 h-10 mx-auto mb-3 opacity-40" />
          <p class="text-sm font-medium">
            {{ activeTab === '推荐' && !userStore.isLoggedIn ? '登录后查看你的专属匹配推荐' : '暂时没有符合条件的可领养宠物' }}
          </p>
          <button
            v-if="activeTab === '推荐' && !userStore.isLoggedIn"
            type="button"
            class="mt-4 h-10 px-5 rounded-2xl bg-[#94492c] text-white text-sm font-bold"
            @click="router.push({ name: 'login', query: { redirect: '/' } })"
          >
            去登录
          </button>
        </div>

        <div v-if="loading" class="bg-white rounded-3xl py-16 px-6 text-center border border-stone-100 text-stone-400">
          <p class="text-sm font-medium">正在加载可领养宠物...</p>
        </div>

        <button
          v-for="animal in animals"
          :key="animal.id"
          type="button"
          class="w-full text-left bg-white rounded-3xl p-3 flex gap-3.5 shadow-[0_2px_8px_-4px_rgba(0,0,0,0.05)] border border-stone-100 items-stretch active:scale-[0.98] transition-all"
          @click="openDetail(animal)"
        >
          <div class="relative w-[115px] h-[145px] rounded-2xl overflow-hidden flex-shrink-0 bg-stone-100">
            <img :src="animal.coverUrl || fallbackCover" class="w-full h-full object-cover" :alt="animal.name" loading="lazy" />
            <div class="absolute top-0 left-0 bg-gradient-to-br from-[#94492c] to-[#b35e3e] text-white text-[10px] font-bold px-2 py-1 rounded-br-xl shadow-sm">
              {{ animal.statusText || '可领养' }}
            </div>
            <div class="absolute bottom-0 left-0 right-0 bg-gradient-to-t from-black/70 to-transparent pt-6 pb-1.5 px-2 flex justify-between items-center text-white/90">
              <span class="text-[10px] font-medium flex items-center"><Navigation class="w-2.5 h-2.5 mr-0.5" /> {{ animalLocationText(animal) }}</span>
            </div>
          </div>

          <div class="flex-1 min-w-0 flex flex-col justify-between py-1">
            <div class="flex items-center justify-between mb-1.5">
              <div class="flex items-baseline gap-2 truncate">
                <span class="font-extrabold text-[#1c1c19] text-[15px] truncate">{{ animal.name }}</span>
                <span class="text-[10px] text-stone-500 font-bold bg-stone-100 px-1.5 py-0.5 rounded">
                  {{ animal.ageText || '年龄未知' }} · {{ genderText(animal.gender) }}
                </span>
              </div>
              <span
                v-if="activeTab === '推荐' && animal.matchPercent"
                class="text-[10px] font-black text-[#94492c] bg-[#94492c]/10 px-2 py-1 rounded-full shrink-0"
              >
                {{ animal.matchPercent }}%匹配
              </span>
            </div>

            <div v-if="activeTab === '推荐'" class="flex justify-end mb-1">
              <button
                type="button"
                class="inline-flex items-center gap-1 text-[10px] font-bold text-stone-400 bg-stone-50 px-2 py-1 rounded-full active:bg-stone-100"
                @click.stop="skipRecommendation(animal)"
              >
                <ThumbsDown class="w-3 h-3" />
                不感兴趣
              </button>
            </div>

            <div class="flex flex-wrap gap-1 mb-2">
              <span
                v-for="tag in (activeTab === '推荐' && animal.tags?.length ? animal.tags : careTags(animal))"
                :key="tag"
                class="text-[9px] px-1.5 py-[3px] rounded bg-[#94492c]/5 text-[#94492c] font-bold border border-[#94492c]/10"
              >
                {{ tag }}
              </span>
            </div>

            <p class="text-[11px] text-stone-500 line-clamp-2 leading-relaxed mb-3 font-medium">
              {{ activeTab === '推荐' && animal.reason ? animal.reason : `${animal.breed || animal.species || '救助动物'}，${animal.size || '体型待确认'}，等待一个稳定的新家。` }}
            </p>

            <div class="mt-auto flex items-center justify-between border-t border-stone-50 pt-2">
              <div class="flex items-center gap-1.5 min-w-0">
                <div class="w-4 h-4 rounded-full bg-[#56642b]/10 flex items-center justify-center shrink-0">
                  <CheckCircle2 class="w-3 h-3 text-[#56642b]" />
                </div>
                <span class="text-[11px] text-stone-700 font-bold truncate">{{ animal.organizationName || '救助机构' }}</span>
              </div>
              <div class="flex items-center text-[9px] text-stone-400 tracking-wider flex-shrink-0">
                <Clock class="w-2.5 h-2.5 mr-0.5" /> 查看详情
              </div>
            </div>
          </div>
        </button>

        <button
          v-if="!loading && animals.length > 0 && hasMore"
          type="button"
          class="w-full h-11 rounded-2xl bg-white border border-stone-100 text-sm font-bold text-stone-600 active:bg-stone-50 disabled:text-stone-300"
          :disabled="loadingMore"
          @click="loadMore"
        >
          {{ loadingMore ? '正在加载...' : '查看更多' }}
        </button>

        <p v-if="!loading && animals.length > 0 && !hasMore" class="text-center text-xs text-stone-300 py-2">
          已经看到当前全部可领养宠物
        </p>
      </div>
    </main>

    <div v-if="showFilterSheet" class="fixed inset-0 z-[110] flex items-end justify-center bg-black/45" @click.self="closeFilterSheet">
      <section class="max-h-[82vh] w-full max-w-md overflow-hidden rounded-t-3xl bg-white pb-[calc(env(safe-area-inset-bottom)+18px)]">
        <div class="flex items-center justify-between border-b border-stone-100 px-5 py-4">
          <div>
            <h2 class="text-[18px] font-extrabold text-[#1c1c19]">筛选宠物</h2>
            <p class="mt-1 text-xs text-stone-400">按领养前最常用的条件缩小列表范围。</p>
          </div>
          <button type="button" class="flex h-9 w-9 items-center justify-center rounded-full bg-stone-100" @click="closeFilterSheet">
            <X class="h-4 w-4" />
          </button>
        </div>

        <div class="max-h-[58vh] overflow-y-auto px-5 py-4">
          <section class="filter-section">
            <h3 class="filter-title">性别</h3>
            <div class="filter-options">
              <button
                v-for="option in genderOptions"
                :key="option.value || 'gender-all'"
                type="button"
                class="filter-option"
                :class="draftFilters.gender === option.value ? 'filter-option-active' : ''"
                @click="setDraftFilter('gender', option.value)"
              >
                {{ option.label }}
              </button>
            </div>
          </section>

          <section class="filter-section">
            <h3 class="filter-title">体型</h3>
            <div class="filter-options">
              <button
                v-for="option in sizeOptions"
                :key="option.value || 'size-all'"
                type="button"
                class="filter-option"
                :class="draftFilters.size === option.value ? 'filter-option-active' : ''"
                @click="setDraftFilter('size', option.value)"
              >
                {{ option.label }}
              </button>
            </div>
          </section>

          <section class="filter-section">
            <h3 class="filter-title">绝育情况</h3>
            <div class="filter-options">
              <button
                v-for="option in sterilizedOptions"
                :key="option.value || 'sterilized-all'"
                type="button"
                class="filter-option"
                :class="draftFilters.sterilized === option.value ? 'filter-option-active' : ''"
                @click="setDraftFilter('sterilized', option.value)"
              >
                {{ option.label }}
              </button>
            </div>
          </section>

          <section class="filter-section">
            <h3 class="filter-title">疫苗状态</h3>
            <div class="filter-options">
              <button
                v-for="option in vaccinationOptions"
                :key="option.value || 'vaccination-all'"
                type="button"
                class="filter-option"
                :class="draftFilters.vaccinationStatus === option.value ? 'filter-option-active' : ''"
                @click="setDraftFilter('vaccinationStatus', option.value)"
              >
                {{ option.label }}
              </button>
            </div>
          </section>

          <section class="filter-section">
            <h3 class="filter-title">年龄</h3>
            <div class="filter-options">
              <button
                v-for="option in ageOptions"
                :key="option.value || 'age-all'"
                type="button"
                class="filter-option"
                :class="draftFilters.ageRange === option.value ? 'filter-option-active' : ''"
                @click="setDraftFilter('ageRange', option.value)"
              >
                {{ option.label }}
              </button>
            </div>
          </section>
        </div>

        <div class="grid grid-cols-[0.9fr_1.4fr] gap-3 border-t border-stone-100 px-5 pt-3">
          <button type="button" class="h-11 rounded-2xl bg-stone-100 text-sm font-extrabold text-stone-600 active:bg-stone-200" @click="resetDraftFilters">
            重置
          </button>
          <button type="button" class="h-11 rounded-2xl bg-[#94492c] text-sm font-extrabold text-white shadow-sm active:scale-[0.98]" @click="applyFilters">
            查看结果
          </button>
        </div>
      </section>
    </div>

    <LocationPreferenceSheet v-model="showLocationSheet" title="选择首页位置" @applied="loadAnimals(true)" />
  </div>
</template>

<style scoped>
.text-shadow {
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}

.hide-scrollbar {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.hide-scrollbar::-webkit-scrollbar {
  display: none;
}

.filter-section + .filter-section {
  margin-top: 22px;
}

.filter-title {
  margin-bottom: 10px;
  color: #1c1c19;
  font-size: 14px;
  font-weight: 900;
}

.filter-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-option {
  min-width: 72px;
  height: 34px;
  border-radius: 14px;
  background: #f5f5f4;
  padding: 0 12px;
  color: #57534e;
  font-size: 12px;
  font-weight: 800;
}

.filter-option-active {
  background: rgb(148 73 44 / 0.1);
  color: #94492c;
  box-shadow: inset 0 0 0 1px rgb(148 73 44 / 0.18);
}
</style>
