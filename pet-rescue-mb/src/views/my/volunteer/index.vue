<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowLeft,
  Award,
  Building2,
  CalendarDays,
  CheckCircle2,
  ClipboardList,
  Clock,
  FileClock,
  LoaderCircle,
  Search,
  Send,
  X
} from 'lucide-vue-next';
import { applyVolunteerApi, getMyVolunteerCenterApi, getVolunteerOrganizationsApi } from '@/api/my';
import { getUserProfileApi } from '@/api/user';
import LocationPreferenceSheet from '@/components/LocationPreferenceSheet.vue';
import { useLocationPreference } from '@/composables/useLocationPreference';
import { useToast } from '@/composables/useToast';
import type { VolunteerApplication, VolunteerCenter, VolunteerMembership, VolunteerOrganization } from '@/types/my';

type RecordFilter = 'all' | 'membership' | 'application';
type VolunteerRecord = VolunteerMembership | VolunteerApplication;
type VolunteerOrganizationWithDistance = VolunteerOrganization & {
  distance?: number | string | null;
  distanceKm?: number | null;
};

const router = useRouter();
const { showToast } = useToast();
const { preference, locationLabel, locationParams } = useLocationPreference();

const loading = ref(false);
const orgLoading = ref(false);
const submitting = ref(false);
const applySheetOpen = ref(false);
const locationSheetOpen = ref(false);
const activeFilter = ref<RecordFilter>('all');
const selectedOrganizationId = ref<number | null>(null);
const applyReason = ref('');
const orgSearchKeyword = ref('');
const profileCity = ref('');
const organizations = ref<VolunteerOrganization[]>([]);
const center = ref<VolunteerCenter>({
  isVolunteer: false,
  totalHours: 0,
  memberships: [],
  applications: []
});

const applicationCount = computed(() => center.value.applications.length);
const activeMemberships = computed(() => center.value.memberships.filter((item) => item.status === 0));
const serviceOrgCount = computed(() => activeMemberships.value.length || center.value.memberships.length);
const hasPendingApplication = computed(() => center.value.applications.some((item) => item.status === 0));
const canApplyOrganizations = computed(() => organizations.value.filter((item) => item.canApply));
const effectiveSortCity = computed(() => {
  if (preference.value.mode === 'city' && preference.value.city) return preference.value.city;
  if (preference.value.mode === 'national' && profileCity.value) return profileCity.value;
  return '';
});
const normalizedEffectiveSortCity = computed(() => normalizeLocationText(effectiveSortCity.value));
const visibleOrganizations = computed(() => {
  const keyword = orgSearchKeyword.value.trim().toLowerCase();
  if (!keyword) return organizations.value;
  return organizations.value.filter((item) => {
    return [item.name, item.city, item.address, item.type, item.introduction]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(keyword));
  });
});
const selectedOrganization = computed(() => {
  return organizations.value.find((item) => item.id === selectedOrganizationId.value) || null;
});
const organizationSortHint = computed(() => {
  if (preference.value.mode === 'geo') return '已按当前位置优先展示距离更近的机构';
  if (preference.value.mode === 'city' && preference.value.city) return `优先展示 ${preference.value.city} 同城机构`;
  if (profileCity.value) return `可选择定位或城市；当前参考资料城市：${profileCity.value}`;
  return '可选择城市或使用定位，系统会优先展示更近的可申请机构';
});

const identityText = computed(() => {
  if (center.value.isVolunteer) return '已认证';
  if (hasPendingApplication.value) return '审核中';
  return '未认证';
});

const identityDesc = computed(() => {
  if (center.value.isVolunteer) return `${serviceOrgCount.value} 个机构`;
  if (hasPendingApplication.value) return '等待机构审核';
  return '暂无有效身份';
});

const allRecords = computed<VolunteerRecord[]>(() => {
  return [...center.value.memberships, ...center.value.applications].sort((a, b) => {
    return getTime(b) - getTime(a);
  });
});

const visibleRecords = computed(() => {
  if (activeFilter.value === 'membership') return center.value.memberships;
  if (activeFilter.value === 'application') return center.value.applications;
  return allRecords.value;
});

const emptyText = computed(() => {
  if (loading.value) return '正在读取志愿记录';
  if (activeFilter.value === 'membership') return '暂无服务机构记录';
  if (activeFilter.value === 'application') return '暂无报名申请记录';
  return '暂无志愿申请或服务记录';
});

const applyTitle = computed(() => {
  if (center.value.isVolunteer) return '申请加入更多机构';
  if (hasPendingApplication.value) return '继续申请其他机构';
  return '申请成为志愿者';
});

const applyHint = computed(() => {
  if (center.value.isVolunteer) return '你已拥有志愿者身份，可继续申请其他救助机构的服务资格。';
  if (hasPendingApplication.value) return '已有申请正在审核，你仍可选择其他机构提交申请。';
  return '选择救助机构并填写申请理由，提交后由所选机构审核。';
});

const goBack = () => {
  router.back();
};

const setFilter = (filter: RecordFilter) => {
  activeFilter.value = filter;
};

const loadOrganizations = async () => {
  try {
    orgLoading.value = true;
    const params = {
      ...(preference.value.mode === 'national' ? {} : locationParams.value),
      ...(preference.value.mode === 'national' && profileCity.value ? { city: profileCity.value } : {})
    };
    const res = await getVolunteerOrganizationsApi(params);
    if (res.code === 0 && res.data) {
      organizations.value = res.data as VolunteerOrganization[];
      if (!selectedOrganizationId.value) {
        selectedOrganizationId.value = firstAvailableOrganizationId();
      }
    }
  } finally {
    orgLoading.value = false;
  }
};

const openApplySheet = async () => {
  applySheetOpen.value = true;
  orgSearchKeyword.value = '';
  if (!profileCity.value) {
    await loadProfileCity();
  }
  await loadOrganizations();
  selectedOrganizationId.value = firstAvailableOrganizationId();
};

const openLocationSheet = () => {
  locationSheetOpen.value = true;
};

const reloadOrganizationsAfterLocationChange = async () => {
  await loadOrganizations();
  selectedOrganizationId.value = firstAvailableOrganizationId();
};

const closeApplySheet = () => {
  if (submitting.value) return;
  applySheetOpen.value = false;
};

const selectOrganization = (organization: VolunteerOrganization) => {
  if (!organization.canApply) return;
  selectedOrganizationId.value = organization.id;
};

const firstAvailableOrganizationId = () => {
  return organizations.value.find((item) => item.canApply)?.id || null;
};

const submitApply = async () => {
  const reason = applyReason.value.trim();
  if (!selectedOrganizationId.value) {
    showToast({ message: '请选择申请机构', type: 'warning' });
    return;
  }
  if (reason.length < 5 || reason.length > 200) {
    showToast({ message: '申请理由需填写 5 到 200 个字符', type: 'warning' });
    return;
  }

  try {
    submitting.value = true;
    const res = await applyVolunteerApi({ organizationId: selectedOrganizationId.value, reason });
    if (res.code === 0) {
      showToast({ message: '志愿者申请已提交', type: 'success' });
      applyReason.value = '';
      selectedOrganizationId.value = null;
      applySheetOpen.value = false;
      activeFilter.value = 'application';
      await Promise.all([loadCenter(), loadOrganizations()]);
    }
  } finally {
    submitting.value = false;
  }
};

const loadCenter = async () => {
  try {
    loading.value = true;
    const res = await getMyVolunteerCenterApi();
    if (res.code === 0 && res.data) {
      center.value = res.data as VolunteerCenter;
    }
  } finally {
    loading.value = false;
  }
};

const loadProfileCity = async () => {
  try {
    const res = await getUserProfileApi();
    if (res.code === 0 && res.data) {
      profileCity.value = res.data.city || '';
    }
  } catch (error) {
    console.error('获取用户所在城市失败', error);
  }
};

const normalizeLocationText = (value: string | null | undefined) => {
  return (value || '').replace(/市|地区|盟|自治州|特别行政区/g, '').trim().toLowerCase();
};

const isSameCity = (organization: VolunteerOrganization) => {
  const city = normalizeLocationText(organization.city);
  return !!city && !!normalizedEffectiveSortCity.value && city === normalizedEffectiveSortCity.value;
};

const getOrganizationDistance = (organization: VolunteerOrganization) => {
  const item = organization as VolunteerOrganizationWithDistance;
  if (typeof item.distanceKm === 'number') return item.distanceKm;
  if (typeof item.distance === 'number') return item.distance;
  if (typeof item.distance === 'string') {
    const parsed = Number.parseFloat(item.distance.replace('km', '').trim());
    return Number.isFinite(parsed) ? parsed : null;
  }
  return null;
};

const organizationDistanceText = (organization: VolunteerOrganization) => {
  const distance = getOrganizationDistance(organization);
  if (distance !== null) return `${distance.toFixed(distance < 10 ? 1 : 0)}km`;
  if (isSameCity(organization)) return '同城优先';
  return organization.city || '城市待补充';
};

const formatDate = (value: string | null) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 10);
};

const getRecordDate = (item: VolunteerRecord) => {
  return 'joinedAt' in item ? item.joinedAt : item.applyAt;
};

const getTime = (item: VolunteerRecord) => {
  const value = getRecordDate(item);
  return value ? new Date(value).getTime() : 0;
};

const isMembership = (item: VolunteerRecord): item is VolunteerMembership => {
  return 'totalHours' in item;
};

onMounted(loadCenter);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    <header class="sticky top-0 z-50 bg-[#94492c] text-white pt-[env(safe-area-inset-top)]">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <span class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">志愿者中心</span>
      </div>

      <div class="px-6 pb-8 pt-4 flex items-center justify-between">
        <div class="flex flex-col">
          <span class="text-white/80 text-[13px] font-medium">累计服务时长</span>
          <div class="flex items-baseline gap-1 mt-1">
            <span class="text-4xl font-extrabold font-mono tracking-tighter">{{ center.totalHours }}</span>
            <span class="text-sm opacity-90">小时</span>
          </div>
          <span class="mt-2 text-[12px] text-white/75">
            来自已认证志愿者机构记录
          </span>
        </div>
        <div class="w-14 h-14 bg-white/20 backdrop-blur-md rounded-full flex items-center justify-center border border-white/30">
          <Award class="w-7 h-7 text-yellow-400 fill-yellow-400/20" />
        </div>
      </div>
    </header>

    <main class="px-4 py-4 -my-4 relative z-10 space-y-4">
      <section class="bg-white rounded-2xl p-4 shadow-[0_4px_20px_-8px_rgba(0,0,0,0.05)]">
        <div class="grid grid-cols-3 gap-3">
          <button
            type="button"
            class="summary-tile"
            :class="activeFilter === 'all' ? 'summary-tile-active' : ''"
            @click="setFilter('all')"
          >
            <span class="summary-icon bg-lime-50 text-lime-600">
              <CheckCircle2 class="w-5 h-5" />
            </span>
            <span class="text-[15px] font-bold leading-5">{{ identityText }}</span>
            <span class="text-[11px] text-stone-400 leading-4">{{ identityDesc }}</span>
          </button>

          <button
            type="button"
            class="summary-tile"
            :class="activeFilter === 'membership' ? 'summary-tile-active' : ''"
            @click="setFilter('membership')"
          >
            <span class="summary-icon bg-[#94492c]/10 text-[#94492c]">
              <Building2 class="w-5 h-5" />
            </span>
            <span class="text-[15px] font-bold leading-5">{{ serviceOrgCount }} 个</span>
            <span class="text-[11px] text-stone-400 leading-4">服务机构</span>
          </button>

          <button
            type="button"
            class="summary-tile"
            :class="activeFilter === 'application' ? 'summary-tile-active' : ''"
            @click="setFilter('application')"
          >
            <span class="summary-icon bg-amber-50 text-amber-600">
              <ClipboardList class="w-5 h-5" />
            </span>
            <span class="text-[15px] font-bold leading-5">{{ applicationCount }} 条</span>
            <span class="text-[11px] text-stone-400 leading-4">报名申请</span>
          </button>
        </div>
      </section>

      <section class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div class="flex items-start justify-between gap-3">
          <div class="min-w-0">
            <h3 class="text-[16px] font-bold">{{ applyTitle }}</h3>
            <p class="mt-1 text-[12px] leading-5 text-stone-500">{{ applyHint }}</p>
          </div>
          <button
            type="button"
            class="shrink-0 rounded-full bg-[#94492c] px-3.5 py-2 text-[12px] font-bold text-white active:scale-95 disabled:bg-stone-300"
            @click="openApplySheet"
          >
            去申请
          </button>
        </div>
      </section>

      <section class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div class="flex items-center justify-between mb-4">
          <h3 class="text-[16px] font-bold flex items-center gap-1.5">
            <CalendarDays class="w-4 h-4 text-[#94492c]" /> 志愿档案
          </h3>
          <span class="text-[12px] text-stone-400">{{ visibleRecords.length }} 条</span>
        </div>

        <div class="mb-4 flex rounded-xl bg-stone-50 p-1 text-[12px] font-bold text-stone-500">
          <button
            type="button"
            class="filter-tab"
            :class="activeFilter === 'all' ? 'filter-tab-active' : ''"
            @click="setFilter('all')"
          >
            全部
          </button>
          <button
            type="button"
            class="filter-tab"
            :class="activeFilter === 'membership' ? 'filter-tab-active' : ''"
            @click="setFilter('membership')"
          >
            服务记录
          </button>
          <button
            type="button"
            class="filter-tab"
            :class="activeFilter === 'application' ? 'filter-tab-active' : ''"
            @click="setFilter('application')"
          >
            申请记录
          </button>
        </div>

        <div v-if="visibleRecords.length" class="space-y-4">
          <article
            v-for="item in visibleRecords"
            :key="`${isMembership(item) ? 'm' : 'a'}-${item.id}`"
            class="border-l-2 border-stone-100 ml-2 pl-4 py-1 relative"
          >
            <div
              class="absolute -left-[5px] top-2 w-2 h-2 rounded-full ring-4 ring-white"
              :class="isMembership(item) ? 'bg-[#94492c]' : 'bg-amber-500'"
            ></div>
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <span class="text-[14px] font-bold block truncate">{{ item.organizationName }}</span>
                <span class="text-[12px] text-stone-500 mt-1 block">
                  <template v-if="isMembership(item)">
                    {{ item.roleName || '机构志愿者' }} · {{ item.statusText }} · {{ item.totalHours || 0 }} 小时
                  </template>
                  <template v-else>
                    志愿者申请 · {{ item.statusText }}
                  </template>
                </span>
              </div>
              <span
                class="shrink-0 rounded-full px-2 py-1 text-[11px] font-bold"
                :class="isMembership(item) ? 'bg-[#94492c]/10 text-[#94492c]' : 'bg-amber-50 text-amber-600'"
              >
                {{ isMembership(item) ? '服务' : '申请' }}
              </span>
            </div>

            <div class="mt-2 flex items-center gap-2 text-[12px] text-stone-400">
              <Clock v-if="isMembership(item)" class="w-3.5 h-3.5" />
              <FileClock v-else class="w-3.5 h-3.5" />
              <span>{{ isMembership(item) ? '加入时间' : '申请时间' }}：{{ formatDate(getRecordDate(item)) }}</span>
            </div>
            <p v-if="!isMembership(item) && item.reason" class="mt-2 text-[12px] leading-5 text-stone-500 line-clamp-2">
              {{ item.reason }}
            </p>
          </article>
        </div>

        <div v-else class="flex flex-col items-center justify-center py-16 text-stone-300">
          <Search class="w-12 h-12 mb-4 opacity-50" />
          <span class="text-[14px]">{{ emptyText }}</span>
        </div>
      </section>
    </main>

    <div
      v-if="applySheetOpen"
      class="fixed inset-0 z-[100] bg-black/40 backdrop-blur-[2px]"
      @click="closeApplySheet"
    ></div>
    <transition name="sheet">
      <section
        v-if="applySheetOpen"
        class="fixed inset-x-0 bottom-0 z-[101] flex h-[92vh] flex-col rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 shadow-[0_-20px_50px_rgba(28,28,25,0.18)]"
      >
        <div class="mx-auto mb-4 h-1.5 w-10 rounded-full bg-stone-200"></div>
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-[18px] font-bold text-[#1c1c19]">志愿者申请</h3>
            <p class="mt-1 text-[12px] leading-5 text-stone-500">提交后会进入待审核状态，通过后才会生成正式志愿者记录和工时。</p>
          </div>
          <button
            type="button"
            class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm"
            @click="closeApplySheet"
          >
            <X class="h-4 w-4" />
          </button>
        </div>

        <div class="min-h-0 flex-1 space-y-3 overflow-y-auto pr-0.5">
          <div class="rounded-2xl bg-white p-3 shadow-sm">
            <div class="mb-3 flex items-center justify-between">
              <span class="text-[14px] font-bold">选择救助机构</span>
              <span class="text-[12px] text-stone-400">{{ canApplyOrganizations.length }} 个可申请</span>
            </div>
            <button
              type="button"
              class="mb-3 flex h-10 w-full items-center justify-between rounded-2xl bg-[#94492c]/5 px-3 text-left text-[12px] font-bold text-[#94492c]"
              @click="openLocationSheet"
            >
              <span>机构位置：{{ locationLabel }}</span>
              <span class="text-[11px] text-[#94492c]/70">切换</span>
            </button>
            <div class="mb-3 flex h-10 items-center rounded-2xl border border-stone-100 bg-stone-50 px-3">
              <Search class="mr-2 h-4 w-4 text-stone-400" />
              <input
                v-model="orgSearchKeyword"
                type="text"
                class="min-w-0 flex-1 bg-transparent text-[13px] text-[#1c1c19] outline-none"
                placeholder="搜索机构名、城市或地址"
              />
            </div>
            <p class="mb-3 text-[11px] leading-4 text-stone-400">{{ organizationSortHint }}</p>

            <div v-if="orgLoading" class="flex items-center justify-center py-8 text-stone-400">
              <LoaderCircle class="mr-2 h-4 w-4 animate-spin" />
              <span class="text-[13px]">正在读取机构</span>
            </div>
            <div v-else-if="visibleOrganizations.length" class="max-h-[38vh] space-y-2 overflow-y-auto pr-0.5">
              <button
                v-for="organization in visibleOrganizations"
                :key="organization.id"
                type="button"
                class="organization-option"
                :class="[
                  selectedOrganizationId === organization.id ? 'organization-option-active' : '',
                  !organization.canApply ? 'opacity-55' : ''
                ]"
                :disabled="!organization.canApply"
                @click="selectOrganization(organization)"
              >
                <div class="min-w-0 text-left">
                  <span class="block truncate text-[14px] font-bold">{{ organization.name }}</span>
                  <span class="mt-1 block truncate text-[12px] text-stone-400">
                    {{ organizationDistanceText(organization) }} · {{ organization.type || '救助机构' }}
                  </span>
                </div>
                <span
                  class="shrink-0 rounded-full px-2 py-1 text-[11px] font-bold"
                  :class="organization.canApply ? 'bg-[#94492c]/10 text-[#94492c]' : 'bg-stone-100 text-stone-400'"
                >
                  {{ organization.canApply ? '可申请' : organization.applicationStatusText || '已加入' }}
                </span>
              </button>
            </div>
            <div v-else class="py-8 text-center text-[13px] text-stone-400">
              {{ orgSearchKeyword ? '没有匹配的救助机构' : '暂无可申请的救助机构' }}
            </div>
          </div>

          <div class="rounded-2xl bg-white p-3 shadow-sm">
            <label class="text-[14px] font-bold" for="volunteer-reason">申请理由</label>
            <textarea
              id="volunteer-reason"
              v-model="applyReason"
              maxlength="200"
              rows="4"
              class="mt-3 w-full resize-none rounded-2xl border border-stone-100 bg-stone-50 px-3 py-3 text-[14px] leading-6 text-[#1c1c19] outline-none focus:border-[#94492c]/40 focus:bg-white"
              placeholder="例如：我周末有固定时间，愿意参与喂养、清洁、活动协助等工作。"
            ></textarea>
            <div class="mt-2 flex items-center justify-between text-[12px] text-stone-400">
              <span>{{ selectedOrganization ? selectedOrganization.name : '请先选择机构' }}</span>
              <span>{{ applyReason.trim().length }}/200</span>
            </div>
          </div>
        </div>
        <button
          type="button"
          class="mt-3 flex h-12 w-full shrink-0 items-center justify-center gap-2 rounded-2xl bg-[#94492c] text-[15px] font-bold text-white active:scale-[0.99] disabled:bg-stone-300"
          :disabled="submitting || !selectedOrganizationId"
          @click="submitApply"
        >
          <LoaderCircle v-if="submitting" class="h-4 w-4 animate-spin" />
          <Send v-else class="h-4 w-4" />
          {{ submitting ? '提交中' : '提交申请' }}
        </button>
      </section>
    </transition>
    <LocationPreferenceSheet v-model="locationSheetOpen" title="选择机构排序位置" @applied="reloadOrganizationsAfterLocationChange" />
  </div>
</template>

<style scoped>
.summary-tile {
  display: flex;
  min-width: 0;
  min-height: 106px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px solid transparent;
  border-radius: 14px;
  background: #fafaf9;
  padding: 10px 6px;
  text-align: center;
  transition: transform 0.15s ease, border-color 0.15s ease, background-color 0.15s ease;
}

.summary-tile:active {
  transform: scale(0.98);
}

.summary-tile-active {
  border-color: rgba(148, 73, 44, 0.18);
  background: rgba(148, 73, 44, 0.05);
}

.summary-icon {
  display: flex;
  width: 40px;
  height: 40px;
  align-items: center;
  justify-content: center;
  border-radius: 9999px;
}

.filter-tab {
  height: 34px;
  flex: 1;
  border-radius: 10px;
  transition: background-color 0.15s ease, color 0.15s ease, box-shadow 0.15s ease;
}

.filter-tab-active {
  background: #ffffff;
  color: #94492c;
  box-shadow: 0 4px 12px -8px rgba(0, 0, 0, 0.35);
}

.organization-option {
  display: flex;
  min-height: 64px;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border: 1px solid #f5f5f4;
  border-radius: 16px;
  background: #fafaf9;
  padding: 10px 12px;
  transition: border-color 0.15s ease, background-color 0.15s ease, transform 0.15s ease;
}

.organization-option:active:not(:disabled) {
  transform: scale(0.99);
}

.organization-option-active {
  border-color: rgba(148, 73, 44, 0.26);
  background: rgba(148, 73, 44, 0.05);
}

.sheet-enter-active,
.sheet-leave-active {
  transition: transform 0.2s ease, opacity 0.2s ease;
}

.sheet-enter-from,
.sheet-leave-to {
  opacity: 0;
  transform: translateY(16px);
}
</style>
