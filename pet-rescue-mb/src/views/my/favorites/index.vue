<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowLeft, HeartOff, LoaderCircle, MapPin, Search, Trash2 } from 'lucide-vue-next';
import { getFavoriteAnimalsApi, unfavoriteAnimalApi } from '@/api/animal';
import type { FavoriteAnimal, MyBatisPage } from '@/types/animal';

const router = useRouter();

const loading = ref(false);
const removingId = ref<number | null>(null);
const searchOpen = ref(false);
const searchKeyword = ref('');
const favorites = ref<FavoriteAnimal[]>([]);
const total = ref(0);

const fallbackCover =
  'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&q=80&w=240&h=240';

const emptyText = computed(() => (loading.value ? '正在读取关注记录' : '暂无关注记录'));
const visibleFavorites = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase();
  if (!keyword) return favorites.value;
  return favorites.value.filter((animal) => {
    return [animal.name, animal.species, animal.breed, animal.size, animal.organizationName, animal.statusText]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(keyword));
  });
});
const listEmptyText = computed(() => {
  if (loading.value) return '正在读取关注记录';
  if (searchKeyword.value.trim()) return '没有匹配的关注记录';
  return '暂无关注记录';
});

const coverOf = (animal: FavoriteAnimal) => {
  // 收藏接口历史上返回 photoUrls，新接口补 coverUrl；这里兼容两种字段，避免旧数据或旧后端显示默认图。
  return animal.coverUrl || animal.photoUrls?.[0] || fallbackCover;
};

const goBack = () => {
  router.back();
};

const openAnimalDetail = (animalId: number) => {
  router.push(`/animals/${animalId}`);
};

const loadFavorites = async () => {
  try {
    loading.value = true;
    const res = await getFavoriteAnimalsApi({ pageNo: 1, pageSize: 50 });
    if (res.code === 0 && res.data) {
      const page = res.data as MyBatisPage<FavoriteAnimal>;
      favorites.value = page.records || [];
      total.value = page.total || 0;
    }
  } finally {
    loading.value = false;
  }
};

const removeFavorite = async (animalId: number) => {
  if (removingId.value) return;
  try {
    removingId.value = animalId;
    const res = await unfavoriteAnimalApi(animalId);
    if (res.code === 0) {
      favorites.value = favorites.value.filter((item) => item.animalId !== animalId);
      total.value = Math.max(0, total.value - 1);
    }
  } finally {
    removingId.value = null;
  }
};

const toggleSearch = () => {
  searchOpen.value = !searchOpen.value;
  if (!searchOpen.value) {
    searchKeyword.value = '';
  }
};

const genderText = (gender: string | null) => {
  if (gender === 'M') return '公';
  if (gender === 'F') return '母';
  return '未知';
};

onMounted(loadFavorites);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">我的关注</h1>
        <div class="w-10 ml-auto flex justify-end">
          <button
            type="button"
            class="w-10 h-10 flex items-center justify-center text-stone-500 active:opacity-50"
            :class="searchOpen ? 'text-[#94492c]' : ''"
            @click="toggleSearch"
          >
            <Search class="w-5 h-5" />
          </button>
        </div>
      </div>
      <div v-if="searchOpen" class="px-4 pb-3">
        <div class="flex h-11 items-center rounded-2xl border border-stone-100 bg-stone-50 px-3">
          <Search class="mr-2 h-4 w-4 text-stone-400" />
          <input
            v-model="searchKeyword"
            type="text"
            class="min-w-0 flex-1 bg-transparent text-[14px] text-[#1c1c19] outline-none"
            placeholder="搜索名称、品种或机构"
          />
        </div>
      </div>
    </header>

    <main class="px-4 py-4 space-y-4">
      <div v-if="loading || visibleFavorites.length === 0" class="flex flex-col items-center justify-center py-24 text-stone-300">
        <LoaderCircle v-if="loading" class="w-10 h-10 mb-4 animate-spin" />
        <HeartOff v-else class="w-12 h-12 mb-4 opacity-60" />
        <span class="text-[14px]">{{ searchOpen ? listEmptyText : emptyText }}</span>
      </div>

      <div
        v-for="animal in visibleFavorites"
        :key="animal.animalId"
        role="button"
        tabindex="0"
        class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] flex gap-4 active:scale-[0.98] transition-transform cursor-pointer"
        @click="openAnimalDetail(animal.animalId)"
        @keydown.enter.prevent="openAnimalDetail(animal.animalId)"
        @keydown.space.prevent="openAnimalDetail(animal.animalId)"
      >
        <div class="w-24 h-24 rounded-xl bg-stone-100 shrink-0 overflow-hidden">
          <img :src="coverOf(animal)" class="w-full h-full object-cover" :alt="animal.name">
        </div>
        <div class="flex flex-col flex-1 py-0.5 min-w-0">
          <div class="flex justify-between items-start gap-2">
            <h3 class="text-[16px] font-bold text-[#1c1c19] leading-tight truncate">{{ animal.name }}</h3>
            <span
              class="text-[10px] px-1.5 py-px rounded border shrink-0"
              :class="animal.status === 1 ? 'bg-orange-50 text-orange-600 border-orange-100' : 'bg-stone-50 text-stone-500 border-stone-200'"
            >
              {{ animal.statusText }}
            </span>
          </div>

          <div class="flex gap-1.5 mt-2 mb-2 flex-wrap">
            <span class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
              {{ animal.size || animal.species || '未标注' }}
            </span>
            <span class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
              {{ genderText(animal.gender) }}
            </span>
            <span v-if="animal.breed" class="bg-[#f8f9fa] text-stone-600 text-[10px] px-1.5 py-px rounded border border-stone-100">
              {{ animal.breed }}
            </span>
          </div>

          <div class="mt-auto flex items-center gap-2">
            <div class="min-w-0 text-[11px] text-stone-400 flex items-center gap-1 flex-1">
              <MapPin class="w-3 h-3 shrink-0" />
              <span class="truncate">{{ animal.organizationName || '救助机构待补充' }}</span>
            </div>
            <button
              @click.stop="removeFavorite(animal.animalId)"
              class="w-8 h-8 rounded-full bg-stone-50 text-stone-400 flex items-center justify-center active:scale-95 disabled:opacity-50"
              :disabled="removingId === animal.animalId"
              aria-label="取消关注"
            >
              <LoaderCircle v-if="removingId === animal.animalId" class="w-4 h-4 animate-spin" />
              <Trash2 v-else class="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>
