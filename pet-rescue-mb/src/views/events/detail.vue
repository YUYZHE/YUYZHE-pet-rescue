<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, CalendarDays, Clock, LoaderCircle, MapPin, Ticket, UsersRound } from 'lucide-vue-next';
import { getEventDetailApi, joinEventApi } from '@/api/event';
import { useToast } from '@/composables/useToast';
import type { AppEvent } from '@/types/event';

const route = useRoute();
const router = useRouter();
const { showToast } = useToast();

const loading = ref(false);
const joining = ref(false);
const event = ref<AppEvent | null>(null);

const canJoin = computed(() => {
  const value = event.value;
  if (!value) return false;
  if (typeof value.canJoin === 'boolean') return value.canJoin;
  return !value.joined && (value.status === 0 || value.status === 1) && new Date(value.endAt).getTime() > Date.now();
});

const loadDetail = async () => {
  const id = Number(route.params.id);
  if (!id) return;
  loading.value = true;
  try {
    const res = await getEventDetailApi(id);
    if (res.code === 0) {
      event.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

const joinEvent = async () => {
  const value = event.value;
  if (!value || !canJoin.value || joining.value) return;
  joining.value = true;
  try {
    const res = await joinEventApi(value.id, { roleName: value.eventType === 1 ? 'volunteer' : 'attendee' });
    if (res.code === 0) {
      event.value = res.data;
      showToast({ message: '报名已提交，等待机构审核', type: 'success' });
    }
  } finally {
    joining.value = false;
  }
};

const goBack = () => {
  router.back();
};

const formatDate = (value: string | null | undefined) => {
  if (!value) return '--';
  return value.replace('T', ' ').slice(0, 16);
};

const eventTypeText = (eventType: number | null | undefined) => {
  if (eventType === 1) return '志愿服务';
  if (eventType === 2) return '领养宣传';
  return '普通公益';
};

const joinButtonText = computed(() => {
  const value = event.value;
  if (!value) return '报名参与';
  if (joining.value) return '提交中';
  if (value.joined) return value.participantStatusText || '已报名';
  if (!canJoin.value && value.joinTip) return value.joinTip;
  if (value.status === 3) return '已取消';
  if (value.status === 2 || new Date(value.endAt).getTime() <= Date.now()) return '已结束';
  return '报名参与';
});

onMounted(loadDetail);
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-28 max-w-md mx-auto">
    <header class="sticky top-0 z-50 bg-white pt-[env(safe-area-inset-top)] border-b border-stone-100">
      <div class="flex items-center h-14 px-4 relative">
        <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-[#1c1c19] active:opacity-50">
          <ArrowLeft class="w-6 h-6" />
        </button>
        <h1 class="absolute left-1/2 -translate-x-1/2 text-[17px] font-bold">活动详情</h1>
      </div>
    </header>

    <main v-if="loading && !event" class="flex flex-col items-center justify-center py-24 text-stone-300">
      <LoaderCircle class="w-7 h-7 mb-3 animate-spin" />
      <span class="text-[14px]">正在读取活动</span>
    </main>

    <main v-else-if="event">
      <div class="relative h-56 bg-stone-100">
        <img v-if="event.coverImage" :src="event.coverImage" :alt="event.title" class="h-full w-full object-cover" />
        <div v-else class="h-full w-full bg-[#94492c]/8 flex items-center justify-center text-[#94492c]">
          <CalendarDays class="w-12 h-12" />
        </div>
        <span class="absolute left-4 top-4 rounded-full bg-white/90 px-3 py-1 text-[12px] font-black text-[#94492c]">
          {{ event.eventTypeText || eventTypeText(event.eventType) }}
        </span>
      </div>

      <section class="rounded-b-3xl bg-white p-5">
        <h2 class="text-[22px] font-black leading-8">{{ event.title }}</h2>
        <p class="mt-1 text-[13px] font-bold text-stone-400">{{ event.organizationName }}</p>
        <p v-if="event.description" class="mt-4 rounded-2xl bg-[#94492c]/5 p-3 text-[13px] leading-6 text-[#6f3b28]">
          {{ event.description }}
        </p>
        <div class="mt-4 space-y-2 text-[14px] text-stone-600">
          <div class="flex items-center gap-2">
            <Clock class="w-4 h-4 text-stone-400" />
            <span>{{ formatDate(event.startAt) }} - {{ formatDate(event.endAt) }}</span>
          </div>
          <div class="flex items-center gap-2">
            <MapPin class="w-4 h-4 text-stone-400" />
            <span>{{ event.location || '地点待通知' }}</span>
          </div>
          <div class="flex items-center gap-2">
            <UsersRound class="w-4 h-4 text-stone-400" />
            <span>{{ event.eventType === 1 ? `计划招募 ${event.volunteersNeeded || 0} 名志愿者` : `${event.participantCount || 0} 人已报名` }}</span>
          </div>
        </div>
        <p v-if="event.eventType === 1 && !event.joined" class="mt-4 rounded-2xl bg-amber-50 p-3 text-[12px] font-bold leading-5 text-amber-700">
          {{ event.joinTip === '需先成为该机构志愿者' ? '若还不是该机构志愿者，请先到“我的-志愿者中心”申请，通过后再报名。' : '志愿服务活动完成后，机构标记已参加会自动累计志愿时长。' }}
        </p>
      </section>

      <section class="m-4 rounded-3xl bg-white p-4">
        <h3 class="mb-3 text-[16px] font-black">活动正文</h3>
        <div v-if="event.contentHtml" class="rich-content text-[14px] leading-7 text-stone-700" v-html="event.contentHtml"></div>
        <p v-else class="text-[14px] leading-7 text-stone-500">机构暂未填写活动正文，请报名后留意机构通知。</p>
      </section>
    </main>

    <footer v-if="event" class="fixed left-1/2 -translate-x-1/2 bottom-0 z-40 w-full max-w-md bg-white/95 backdrop-blur border-t border-stone-100 px-4 pt-3 pb-[calc(env(safe-area-inset-bottom)+12px)]">
      <button
        type="button"
        class="flex h-12 w-full items-center justify-center gap-2 rounded-2xl text-[15px] font-black active:scale-[0.98] disabled:opacity-60"
        :class="canJoin ? 'bg-[#94492c] text-white' : 'bg-stone-100 text-stone-400'"
        :disabled="!canJoin || joining"
        @click="joinEvent"
      >
        <Ticket class="h-5 w-5" />
        {{ joinButtonText }}
      </button>
    </footer>
  </div>
</template>

<style scoped>
.rich-content {
  overflow-wrap: anywhere;
  word-break: break-word;
}

.rich-content :deep(*) {
  max-width: 100%;
  box-sizing: border-box;
}

.rich-content :deep(img) {
  display: block;
  max-width: 100%;
  height: auto;
  border-radius: 16px;
  margin: 12px auto;
  object-fit: contain;
}

.rich-content :deep(p) {
  min-height: 1em;
  margin: 0 0 12px;
  color: #57534e;
}

.rich-content :deep(ul),
.rich-content :deep(ol) {
  padding-left: 20px;
  margin: 0 0 12px;
}

.rich-content :deep(ul) {
  list-style: disc;
}

.rich-content :deep(ol) {
  list-style: decimal;
}

.rich-content :deep(li) {
  margin: 4px 0;
}

.rich-content :deep(h1),
.rich-content :deep(h2),
.rich-content :deep(h3) {
  margin: 14px 0 8px;
  color: #1c1c19;
  font-weight: 900;
  line-height: 1.35;
}

.rich-content :deep(h1) {
  font-size: 22px;
}

.rich-content :deep(h2) {
  font-size: 19px;
}

.rich-content :deep(h3) {
  font-size: 17px;
}

.rich-content :deep(blockquote) {
  margin: 12px 0;
  border-left: 4px solid #94492c;
  border-radius: 0 14px 14px 0;
  background: rgba(148, 73, 44, 0.06);
  padding: 10px 12px;
  color: #6f3b28;
}

.rich-content :deep(a) {
  color: #94492c;
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.rich-content :deep(strong),
.rich-content :deep(b) {
  color: #1c1c19;
  font-weight: 800;
}

.rich-content :deep(table) {
  display: block;
  width: 100%;
  overflow-x: auto;
  border-collapse: collapse;
  margin: 12px 0;
  white-space: nowrap;
}

.rich-content :deep(th),
.rich-content :deep(td) {
  border: 1px solid #e7e5e4;
  padding: 8px 10px;
  text-align: left;
}

.rich-content :deep(th) {
  background: #f5f5f4;
  color: #292524;
  font-weight: 800;
}

.rich-content :deep(video),
.rich-content :deep(iframe) {
  display: block;
  width: 100%;
  aspect-ratio: 16 / 9;
  height: auto;
  border: 0;
  border-radius: 16px;
  margin: 12px 0;
  background: #1c1c19;
}

.rich-content :deep(pre) {
  overflow-x: auto;
  border-radius: 14px;
  background: #292524;
  padding: 12px;
  color: #fafaf9;
  font-size: 12px;
  line-height: 1.7;
}

.rich-content :deep(code) {
  border-radius: 6px;
  background: #f5f5f4;
  padding: 2px 5px;
  color: #94492c;
  font-size: 12px;
}

.rich-content :deep(pre code) {
  background: transparent;
  padding: 0;
  color: inherit;
}

.rich-content :deep(figure) {
  margin: 12px 0;
}

.rich-content :deep(figcaption) {
  margin-top: 6px;
  text-align: center;
  color: #a8a29e;
  font-size: 12px;
}
</style>
