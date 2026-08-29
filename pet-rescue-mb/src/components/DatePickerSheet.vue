<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue';
import { CalendarDays, Check, X } from 'lucide-vue-next';

const props = withDefaults(defineProps<{
  open: boolean;
  modelValue?: string | null;
  title?: string;
  description?: string;
  min?: string;
  max?: string;
  defaultValue?: string;
  clearable?: boolean;
}>(), {
  title: '选择日期',
  description: '',
  min: '1900-01-01',
  max: () => new Date().toISOString().slice(0, 10),
  defaultValue: '2000-01-01',
  clearable: true
});

const emit = defineEmits<{
  'update:open': [value: boolean];
  'update:modelValue': [value: string];
  confirm: [value: string];
  clear: [];
}>();

const rootRef = ref<HTMLElement | null>(null);
const selectedYear = ref(2000);
const selectedMonth = ref(1);
const selectedDay = ref(1);
const scrollTimers: Partial<Record<PickerKind, number>> = {};

const minParts = computed(() => parseDate(props.min) || { year: 1900, month: 1, day: 1 });
const maxParts = computed(() => parseDate(props.max) || parseDate(new Date().toISOString().slice(0, 10))!);

const years = computed(() => {
  const items: number[] = [];
  for (let year = maxParts.value.year; year >= minParts.value.year; year -= 1) {
    items.push(year);
  }
  return items;
});

const months = computed(() => {
  const items: number[] = [];
  const minMonth = selectedYear.value === minParts.value.year ? minParts.value.month : 1;
  const maxMonth = selectedYear.value === maxParts.value.year ? maxParts.value.month : 12;
  for (let month = minMonth; month <= maxMonth; month += 1) {
    items.push(month);
  }
  return items;
});

const days = computed(() => {
  const items: number[] = [];
  const lastDay = getDaysInMonth(selectedYear.value, selectedMonth.value);
  const minDay = selectedYear.value === minParts.value.year && selectedMonth.value === minParts.value.month
    ? minParts.value.day
    : 1;
  const maxDay = selectedYear.value === maxParts.value.year && selectedMonth.value === maxParts.value.month
    ? Math.min(maxParts.value.day, lastDay)
    : lastDay;
  for (let day = minDay; day <= maxDay; day += 1) {
    items.push(day);
  }
  return items;
});

const selectedDate = computed(() => formatDate(selectedYear.value, selectedMonth.value, selectedDay.value));
const displayDate = computed(() => selectedDate.value.replaceAll('-', ' / '));

watch(() => props.open, async (open) => {
  if (!open) return;
  applyInitialValue();
  await nextTick();
  scrollSelectedIntoView();
});

watch([selectedYear, selectedMonth], async () => {
  normalizeSelection();
  await nextTick();
  scrollSelectedIntoView();
});

const close = () => {
  emit('update:open', false);
};

const selectYear = async (year: number) => {
  selectedYear.value = year;
  normalizeSelection();
  await nextTick();
  scrollSelectedIntoView('year');
};

const selectMonth = async (month: number) => {
  selectedMonth.value = month;
  normalizeSelection();
  await nextTick();
  scrollSelectedIntoView('month');
};

const selectDay = async (day: number) => {
  selectedDay.value = day;
  await nextTick();
  scrollSelectedIntoView('day');
};

const confirm = () => {
  syncAllColumnsFromScroll();
  emit('update:modelValue', selectedDate.value);
  emit('confirm', selectedDate.value);
  close();
};

const clear = () => {
  emit('update:modelValue', '');
  emit('clear');
  close();
};

const onColumnScroll = (kind: PickerKind, event: Event) => {
  const column = event.currentTarget as HTMLElement;
  window.clearTimeout(scrollTimers[kind]);
  scrollTimers[kind] = window.setTimeout(() => {
    syncSelectionFromColumn(kind, column);
  }, 80);
};

function applyInitialValue() {
  const parsed = parseDate(props.modelValue || '') || parseDate(props.defaultValue) || maxParts.value;
  const normalized = clampDateParts(parsed);
  selectedYear.value = normalized.year;
  selectedMonth.value = normalized.month;
  selectedDay.value = normalized.day;
  normalizeSelection();
}

function normalizeSelection() {
  selectedYear.value = clampToList(selectedYear.value, years.value);
  selectedMonth.value = clampToList(selectedMonth.value, months.value);
  selectedDay.value = clampToList(selectedDay.value, days.value);
}

function clampDateParts(value: DateParts) {
  const min = props.min;
  const max = props.max;
  const current = formatDate(value.year, value.month, value.day);
  if (current < min) return minParts.value;
  if (current > max) return maxParts.value;
  return value;
}

function clampToList(value: number, items: number[]) {
  if (items.includes(value)) return value;
  return items.reduce((closest, item) => Math.abs(item - value) < Math.abs(closest - value) ? item : closest, items[0] || value);
}

function scrollSelectedIntoView(type?: PickerKind) {
  const root = rootRef.value;
  if (!root) return;
  const targets: PickerKind[] = type ? [type] : ['year', 'month', 'day'];
  targets.forEach((target) => {
    const column = root.querySelector<HTMLElement>(`[data-column="${target}"]`);
    if (!column) return;
    const items = getItemsByKind(target);
    const selected = getSelectedByKind(target);
    const index = items.indexOf(selected);
    if (index < 0) return;
    column.scrollTo({ top: index * getPickerItemHeight(column), behavior: 'auto' });
  });
}

function syncAllColumnsFromScroll() {
  const root = rootRef.value;
  if (!root) return;
  (['year', 'month', 'day'] as PickerKind[]).forEach((kind) => {
    const column = root.querySelector<HTMLElement>(`[data-column="${kind}"]`);
    if (column) syncSelectionFromColumn(kind, column);
  });
}

function syncSelectionFromColumn(kind: PickerKind, column: HTMLElement) {
  const items = getItemsByKind(kind);
  if (!items.length) return;
  const index = Math.min(items.length - 1, Math.max(0, Math.round(column.scrollTop / getPickerItemHeight(column))));
  const value = items[index];
  if (!value) return;
  if (kind === 'year') {
    selectedYear.value = value;
  } else if (kind === 'month') {
    selectedMonth.value = value;
  } else {
    selectedDay.value = value;
  }
  normalizeSelection();
}

function getItemsByKind(kind: PickerKind) {
  if (kind === 'year') return years.value;
  if (kind === 'month') return months.value;
  return days.value;
}

function getSelectedByKind(kind: PickerKind) {
  if (kind === 'year') return selectedYear.value;
  if (kind === 'month') return selectedMonth.value;
  return selectedDay.value;
}

function getPickerItemHeight(column: HTMLElement) {
  const item = column.querySelector<HTMLElement>('.picker-item');
  return item?.offsetHeight || 44;
}

function parseDate(value: string): DateParts | null {
  const matched = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!matched) return null;
  const year = Number(matched[1]);
  const month = Number(matched[2]);
  const day = Number(matched[3]);
  if (!year || month < 1 || month > 12 || day < 1 || day > getDaysInMonth(year, month)) return null;
  return { year, month, day };
}

function getDaysInMonth(year: number, month: number) {
  return new Date(year, month, 0).getDate();
}

function formatDate(year: number, month: number, day: number) {
  return `${year}-${pad(month)}-${pad(day)}`;
}

function pad(value: number) {
  return String(value).padStart(2, '0');
}

type DateParts = {
  year: number;
  month: number;
  day: number;
};

type PickerKind = 'year' | 'month' | 'day';

onBeforeUnmount(() => {
  Object.values(scrollTimers).forEach((timer) => {
    if (timer) window.clearTimeout(timer);
  });
});
</script>

<template>
  <Teleport to="body">
    <transition name="fade">
      <div v-if="open" class="fixed inset-0 z-[100] bg-black/40 backdrop-blur-[2px]" @click.self="close"></div>
    </transition>

    <transition name="sheet">
      <section
        v-if="open"
        ref="rootRef"
        class="fixed inset-x-0 bottom-0 z-[101] rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 text-[#1c1c19] shadow-[0_-20px_50px_rgba(28,28,25,0.18)]"
        role="dialog"
        aria-modal="true"
      >
        <div class="mx-auto mb-4 h-1.5 w-12 rounded-full bg-stone-300"></div>
        <header class="mb-4 flex items-start justify-between gap-4">
          <div>
            <h2 class="text-[18px] font-bold">{{ title }}</h2>
            <p v-if="description" class="mt-1 text-[12px] leading-5 text-stone-500">{{ description }}</p>
          </div>
          <button class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border-none bg-white text-stone-500 shadow-sm active:scale-95" @click="close">
            <X class="h-5 w-5" />
          </button>
        </header>

        <div class="mb-3 flex items-center justify-between rounded-2xl bg-white px-4 py-3 shadow-sm">
          <div class="flex items-center gap-2 text-[13px] font-medium text-stone-500">
            <CalendarDays class="h-4 w-4 text-[#94492c]" />
            <span>当前选择</span>
          </div>
          <span class="text-[16px] font-bold tabular-nums text-[#94492c]">{{ displayDate }}</span>
        </div>

        <div class="relative grid grid-cols-[1.25fr_1fr_1fr] gap-2 overflow-hidden rounded-3xl bg-white p-3 shadow-sm">
          <div class="pointer-events-none absolute left-3 right-3 top-1/2 h-11 -translate-y-1/2 rounded-2xl bg-[#94492c]/8 ring-1 ring-[#94492c]/10"></div>

          <div class="relative">
            <div class="mb-2 text-center text-[11px] font-bold text-stone-400">年</div>
            <div class="picker-column" data-column="year" @scroll.passive="onColumnScroll('year', $event)">
              <button
                v-for="year in years"
                :key="year"
                type="button"
                data-picker="year"
                :data-selected="selectedYear === year"
                :class="['picker-item', selectedYear === year && 'picker-item-active']"
                @click="selectYear(year)"
              >
                {{ year }}
              </button>
            </div>
          </div>

          <div class="relative">
            <div class="mb-2 text-center text-[11px] font-bold text-stone-400">月</div>
            <div class="picker-column" data-column="month" @scroll.passive="onColumnScroll('month', $event)">
              <button
                v-for="month in months"
                :key="month"
                type="button"
                data-picker="month"
                :data-selected="selectedMonth === month"
                :class="['picker-item', selectedMonth === month && 'picker-item-active']"
                @click="selectMonth(month)"
              >
                {{ month }}
              </button>
            </div>
          </div>

          <div class="relative">
            <div class="mb-2 text-center text-[11px] font-bold text-stone-400">日</div>
            <div class="picker-column" data-column="day" @scroll.passive="onColumnScroll('day', $event)">
              <button
                v-for="day in days"
                :key="day"
                type="button"
                data-picker="day"
                :data-selected="selectedDay === day"
                :class="['picker-item', selectedDay === day && 'picker-item-active']"
                @click="selectDay(day)"
              >
                {{ day }}
              </button>
            </div>
          </div>
        </div>

        <div class="mt-4 grid gap-3" :class="clearable ? 'grid-cols-2' : 'grid-cols-1'">
          <button v-if="clearable" type="button" class="h-12 rounded-2xl border-none bg-white text-[15px] font-bold text-stone-600 shadow-sm active:scale-[0.99]" @click="clear">
            清空
          </button>
          <button type="button" class="flex h-12 items-center justify-center gap-2 rounded-2xl border-none bg-[#94492c] text-[15px] font-bold text-white shadow-[0_10px_25px_rgba(148,73,44,0.24)] active:scale-[0.99]" @click="confirm">
            <Check class="h-4 w-4" />
            确定
          </button>
        </div>
      </section>
    </transition>
  </Teleport>
</template>

<style scoped>
.picker-column {
  position: relative;
  z-index: 1;
  height: 13.75rem;
  overflow-y: auto;
  scroll-snap-type: y mandatory;
  overscroll-behavior: contain;
  padding: 5.5rem 0;
  scrollbar-width: none;
}

.picker-column::-webkit-scrollbar {
  display: none;
}

.picker-item {
  display: flex;
  height: 2.75rem;
  width: 100%;
  scroll-snap-align: center;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 1rem;
  background: transparent;
  color: #78716c;
  font-size: 1rem;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  transition: color 0.16s ease, transform 0.16s ease;
}

.picker-item-active {
  color: #94492c;
  transform: scale(1.04);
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
