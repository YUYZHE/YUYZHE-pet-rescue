<script setup lang="ts">
import { computed, ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowLeft, ChevronRight, Camera, Check, Search, X } from 'lucide-vue-next';
import { useToast } from '@/composables/useToast';
import { getUserProfileApi, updateUserProfileApi } from '@/api/user';
import { useUserStore } from '@/stores/user';
import ImageCropUploadSheet from '@/components/ImageCropUploadSheet.vue';
import DatePickerSheet from '@/components/DatePickerSheet.vue';
import { chinaRegions } from '@/constants/regions';
import type { FileUploadResult } from '@/api/file';
import type { UserProfile } from '@/types/user';

const router = useRouter();
const { showToast } = useToast();
const userStore = useUserStore();
const avatarUploaderOpen = ref(false);
const genderSheetOpen = ref(false);
const birthDateSheetOpen = ref(false);
const occupationSheetOpen = ref(false);
const regionSheetOpen = ref(false);
const preferenceSheetOpen = ref(false);
const defaultAvatar = 'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&q=80&w=150&h=150';

type PreferenceKey = 'preferredSpecies' | 'preferredSize' | 'activityLevel' | 'petExperienceLevel' | 'housingType' | 'careTimeLevel';
type PreferenceValue = string | number;
type PreferenceOption = {
  value: PreferenceValue;
  label: string;
  description?: string;
};
type OccupationOption = {
  value: string;
  label: string;
  description: string;
};

const genderOptions = [
  { value: 'M', label: '男' },
  { value: 'F', label: '女' },
  { value: 'O', label: '其他' },
  { value: 'U', label: '保密' }
];

const occupationOptions: OccupationOption[] = [
  { value: 'student', label: '学生', description: '课业时间相对固定，可补充假期照护安排' },
  { value: 'employee', label: '企业职员', description: '常规工作日通勤，适合评估日常陪伴时间' },
  { value: 'civil_service', label: '公务员/事业单位', description: '作息通常稳定，便于安排回访和沟通' },
  { value: 'education_research', label: '教育/科研', description: '包含教师、科研人员、培训从业者' },
  { value: 'medical_care', label: '医疗/护理', description: '排班可能变化，建议同步填写照护时间' },
  { value: 'tech_internet', label: '互联网/技术', description: '可用于判断远程办公和时间弹性' },
  { value: 'finance_legal', label: '金融/法律/咨询', description: '工作强度差异较大，推荐结合活动量判断' },
  { value: 'service_retail', label: '服务业/零售', description: '可能轮班，适合进一步说明可服务时段' },
  { value: 'self_employed', label: '个体经营/自由职业', description: '时间弹性较高，但稳定性需要补充说明' },
  { value: 'retired', label: '退休', description: '通常有更多在家陪伴时间' },
  { value: 'homemaker', label: '全职照护家庭', description: '适合评估家庭日常照护资源' },
  { value: 'prefer_not_to_say', label: '暂不透露', description: '不参与职业维度的推荐加权' }
];

const preferenceGroups: Record<PreferenceKey, { title: string; description: string; options: PreferenceOption[] }> = {
  preferredSpecies: {
    title: '偏好物种',
    description: '用于推荐算法优先排序，不影响你浏览全部宠物',
    options: [
      { value: 'any', label: '都可以', description: '猫狗都愿意了解' },
      { value: 'cat', label: '更想养猫', description: '优先推荐猫咪' },
      { value: 'dog', label: '更想养狗', description: '优先推荐狗狗' }
    ]
  },
  preferredSize: {
    title: '偏好体型',
    description: '结合住房条件计算匹配度',
    options: [
      { value: 'any', label: '都可以', description: '不按体型限制推荐' },
      { value: 'small', label: '小型', description: '适合空间较紧凑的家庭' },
      { value: 'medium', label: '中型', description: '适合多数家庭环境' },
      { value: 'large', label: '大型', description: '更需要活动空间和照护时间' }
    ]
  },
  activityLevel: {
    title: '你的活动量',
    description: '用于匹配宠物活跃度',
    options: [
      { value: 1, label: '偏安静', description: '更适合低活动量宠物' },
      { value: 2, label: '中等', description: '日常可陪玩或散步' },
      { value: 3, label: '较高', description: '能接受高活跃度宠物' }
    ]
  },
  petExperienceLevel: {
    title: '养宠经验',
    description: '用于判断是否适配高照护难度宠物',
    options: [
      { value: 0, label: '暂无经验', description: '优先推荐照护难度较低的宠物' },
      { value: 1, label: '有少量经验', description: '了解基础照护' },
      { value: 2, label: '经验丰富', description: '能处理更复杂的照护需求' }
    ]
  },
  housingType: {
    title: '住房类型',
    description: '用于结合体型和活动空间计算匹配度',
    options: [
      { value: 1, label: '公寓/小户型', description: '空间较紧凑' },
      { value: 2, label: '普通住宅', description: '常规家庭居住环境' },
      { value: 3, label: '带院/空间充足', description: '可承载更多活动需求' }
    ]
  },
  careTimeLevel: {
    title: '每日照护时间',
    description: '用于匹配宠物陪伴需求',
    options: [
      { value: 1, label: '较少', description: '工作日可照护时间有限' },
      { value: 2, label: '中等', description: '每天有固定陪伴时间' },
      { value: 3, label: '较多', description: '能提供较长时间陪伴和训练' }
    ]
  }
};

const activePreferenceKey = ref<PreferenceKey>('preferredSpecies');
const regionSearchKeyword = ref('');
const activeProvince = ref(chinaRegions[0]?.name || '');

const goBack = () => {
  router.back();
};

const isLoading = ref(false);

const profile = ref<Partial<UserProfile>>({
  avatar: defaultAvatar,
  avatarObjectName: '',
  nickname: '',
  realName: '',
  gender: 'U',
  birthDate: '',
  occupation: '',
  province: '',
  city: '',
  address: '',
  preferredSpecies: 'any',
  preferredSize: 'any',
  activityLevel: 2,
  petExperienceLevel: 1,
  housingType: 2,
  careTimeLevel: 2,
  homeSize: '',
  petExperience: '',
  dailyActivity: '',
  hasChildren: false,
  hasElderly: false,
  hobbies: ''
});

const genderLabel = computed(() => genderOptions.find(item => item.value === profile.value.gender)?.label || '保密');
const birthDateLabel = computed(() => profile.value.birthDate || '请选择');
const occupationLabel = computed(() => {
  return occupationOptions.find(item => item.value === profile.value.occupation)?.label || profile.value.occupation || '请选择';
});
const regionLabel = computed(() => {
  if (profile.value.province && profile.value.city) return `${profile.value.province} ${profile.value.city}`;
  if (profile.value.province) return profile.value.province;
  return '请选择省市';
});
const visibleRegions = computed(() => {
  const keyword = regionSearchKeyword.value.trim();
  if (!keyword) return chinaRegions;
  return chinaRegions.filter((item) => {
    return item.name.includes(keyword) || item.cities.some((city) => city.name.includes(keyword));
  });
});
const currentRegion = computed(() => {
  return visibleRegions.value.find((item) => item.name === activeProvince.value) || visibleRegions.value[0] || null;
});
const visibleCities = computed(() => {
  const keyword = regionSearchKeyword.value.trim();
  const cities = currentRegion.value?.cities || [];
  if (!keyword) return cities;
  return cities.filter((city) => city.name.includes(keyword) || currentRegion.value?.name.includes(keyword));
});
const activePreferenceGroup = computed(() => preferenceGroups[activePreferenceKey.value]);
const activePreferenceValue = computed(() => profile.value[activePreferenceKey.value]);

const preferenceLabel = (key: PreferenceKey) => {
  const value = profile.value[key];
  return preferenceGroups[key].options.find(item => item.value === value)?.label || '请选择';
};

const loadProfile = async () => {
  try {
    const res = await getUserProfileApi();
    if (res.code === 0 && res.data) {
      profile.value.avatar = res.data.avatar || defaultAvatar;
      profile.value.avatarObjectName = res.data.avatarObjectName || '';
      profile.value.nickname = res.data.nickname || '';
      profile.value.realName = res.data.realName || '';
      profile.value.gender = res.data.gender || 'U';
      profile.value.birthDate = res.data.birthDate || '';
      profile.value.occupation = res.data.occupation || '';
      profile.value.province = res.data.province || '';
      profile.value.city = res.data.city || '';
      profile.value.address = res.data.address || '';
      profile.value.preferredSpecies = res.data.preferredSpecies || 'any';
      profile.value.preferredSize = res.data.preferredSize || 'any';
      profile.value.activityLevel = res.data.activityLevel ?? 2;
      profile.value.petExperienceLevel = res.data.petExperienceLevel ?? 1;
      profile.value.housingType = res.data.housingType ?? 2;
      profile.value.careTimeLevel = res.data.careTimeLevel ?? 2;
      profile.value.homeSize = res.data.homeSize || '';
      profile.value.petExperience = res.data.petExperience || '';
      profile.value.dailyActivity = res.data.dailyActivity || '';
      profile.value.hasChildren = !!res.data.hasChildren;
      profile.value.hasElderly = !!res.data.hasElderly;
      profile.value.hobbies = res.data.hobbies || '';
    }
  } catch (error) {
    console.error('获取个人档案失败', error);
  }
};

const onSave = async () => {
  if (isLoading.value) return;
  isLoading.value = true;
  try {
    const payload = {
      nickname: profile.value.nickname,
      avatarObjectName: profile.value.avatarObjectName || '',
      realName: profile.value.realName,
      gender: profile.value.gender,
      birthDate: profile.value.birthDate || null,
      occupation: profile.value.occupation,
      province: profile.value.province,
      city: profile.value.city,
      address: profile.value.address,
      preferredSpecies: profile.value.preferredSpecies || 'any',
      preferredSize: profile.value.preferredSize || 'any',
      activityLevel: profile.value.activityLevel ?? 2,
      petExperienceLevel: profile.value.petExperienceLevel ?? 1,
      housingType: profile.value.housingType ?? 2,
      careTimeLevel: profile.value.careTimeLevel ?? 2,
      homeSize: profile.value.homeSize,
      petExperience: profile.value.petExperience,
      dailyActivity: profile.value.dailyActivity,
      hasChildren: profile.value.hasChildren ? 1 : 0,
      hasElderly: profile.value.hasElderly ? 1 : 0,
      hobbies: profile.value.hobbies
    };
    const res = await updateUserProfileApi(payload as Partial<UserProfile>);
    if (res.code === 0) {
      userStore.patchUserInfo({
        username: res.data?.nickname || profile.value.nickname || userStore.userInfo?.username || '',
        profileCompleted: true
      });
      showToast({ message: '资料保存成功', type: 'success' });
      goBack();
    } else {
      showToast({ message: res.msg || '保存失败', type: 'error' });
    }
  } catch (error) {
    console.error('保存失败', error);
  } finally {
    isLoading.value = false;
  }
};

const onUploadAvatar = () => {
  avatarUploaderOpen.value = true;
};

const onAvatarUploaded = (file: FileUploadResult) => {
  profile.value.avatarObjectName = file.objectName;
  profile.value.avatar = file.previewUrl;
};

const openGenderSheet = () => {
  genderSheetOpen.value = true;
};

const selectGender = (value: string) => {
  profile.value.gender = value;
  genderSheetOpen.value = false;
};

const openBirthDateSheet = () => {
  birthDateSheetOpen.value = true;
};

const onBirthDateConfirm = (value: string) => {
  profile.value.birthDate = value;
};

const onBirthDateClear = () => {
  profile.value.birthDate = '';
};

const openOccupationSheet = () => {
  occupationSheetOpen.value = true;
};

const selectOccupation = (value: string) => {
  profile.value.occupation = value;
  occupationSheetOpen.value = false;
};

const openRegionSheet = () => {
  activeProvince.value = profile.value.province || chinaRegions[0]?.name || '';
  regionSearchKeyword.value = '';
  regionSheetOpen.value = true;
};

const selectProvince = (province: string) => {
  activeProvince.value = province;
};

const selectCity = (city: string) => {
  const province = currentRegion.value?.name || activeProvince.value;
  profile.value.province = province;
  profile.value.city = city;
  regionSheetOpen.value = false;
};

const openPreferenceSheet = (key: PreferenceKey) => {
  activePreferenceKey.value = key;
  preferenceSheetOpen.value = true;
};

const selectPreference = (value: PreferenceValue) => {
  profile.value[activePreferenceKey.value] = value as never;
  preferenceSheetOpen.value = false;
};

onMounted(() => {
  loadProfile();
});
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] text-[#1c1c19] font-sans pb-10">
    
    <header class="sticky top-0 z-50 bg-white shadow-[0_2px_10px_-4px_rgba(0,0,0,0.05)] pt-[env(safe-area-inset-top)] flex items-center justify-between h-14 px-4">
      <button @click="goBack" class="w-10 h-10 flex items-center justify-start text-stone-600 active:opacity-50 border-none bg-transparent">
        <ArrowLeft class="w-6 h-6" />
      </button>
      <h1 class="text-[17px] font-bold text-center">完善个人资料</h1>
      <button @click="onSave" :disabled="isLoading" :class="['w-10 h-10 flex items-center justify-end active:opacity-50 font-bold border-none bg-transparent', isLoading ? 'text-stone-300' : 'text-[#94492c]']">
        <span>{{ isLoading ? '保存中' : '保存' }}</span>
      </button>
    </header>

    <main class="px-4 py-6 space-y-6">
      <section class="flex flex-col items-center justify-center pt-2 pb-6 relative">
        <div class="w-24 h-24 rounded-full border-4 border-white shadow-xl overflow-hidden bg-[#f8f9fa] relative cursor-pointer group mb-3" @click="onUploadAvatar">
          <img :src="profile.avatar || ''" class="w-full h-full object-cover">
          <div class="absolute inset-0 bg-black/30 flex items-center justify-center opacity-0 active:opacity-100 transition-opacity">
            <Camera class="w-6 h-6 text-white" />
          </div>
        </div>
        <span class="text-[12px] text-stone-400 font-medium">点击更换头像</span>
      </section>

      <!-- 核心信息 -->
      <div class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] space-y-4">
        <div class="pb-3 border-b border-stone-50">
          <h2 class="text-[15px] font-bold text-[#1c1c19]">基础信息</h2>
        </div>
        
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">昵称</span>
          <input v-model="profile.nickname" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="如何称呼您" />
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">真实姓名</span>
          <input v-model="profile.realName" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="未填写" />
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">性别</span>
          <button type="button" @click="openGenderSheet" class="flex items-center justify-end flex-1 gap-1 text-[15px] font-medium cursor-pointer text-[#1c1c19] active:opacity-50 border-none bg-transparent">
            <span>{{ genderLabel }}</span>
            <ChevronRight class="w-4 h-4 text-stone-300" />
          </button>
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">出生日期</span>
          <button type="button" @click="openBirthDateSheet" class="flex items-center justify-end flex-1 gap-1 text-[15px] font-medium cursor-pointer border-none bg-transparent active:opacity-50" :class="profile.birthDate ? 'text-[#1c1c19]' : 'text-stone-400'">
            <span>{{ birthDateLabel }}</span>
            <ChevronRight class="w-4 h-4 text-stone-300" />
          </button>
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">职业</span>
          <button type="button" @click="openOccupationSheet" class="flex items-center justify-end flex-1 gap-1 text-[15px] font-medium cursor-pointer border-none bg-transparent active:opacity-50" :class="profile.occupation ? 'text-[#1c1c19]' : 'text-stone-400'">
            <span>{{ occupationLabel }}</span>
            <ChevronRight class="w-4 h-4 text-stone-300" />
          </button>
        </div>
      </div>

      <!-- 联系信息 -->
      <div class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] space-y-4">
        <div class="pb-3 border-b border-stone-50">
          <h2 class="text-[15px] font-bold text-[#1c1c19]">联系与地址</h2>
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">所在地区</span>
          <button type="button" @click="openRegionSheet" class="flex items-center justify-end flex-1 gap-1 text-[15px] font-medium cursor-pointer border-none bg-transparent active:opacity-50" :class="profile.province || profile.city ? 'text-[#1c1c19]' : 'text-stone-400'">
            <span class="truncate">{{ regionLabel }}</span>
            <ChevronRight class="w-4 h-4 shrink-0 text-stone-300" />
          </button>
        </div>
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-24">详细地址</span>
          <input v-model="profile.address" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="可用于收件或领养家访" />
        </div>
      </div>

      <!-- 领养画像区 (pr_user_profile 特有深度信息) -->
      <div class="bg-white rounded-2xl p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] space-y-4">
        <div class="flex items-center justify-between pb-3 border-b border-stone-50">
          <div class="flex flex-col">
            <h2 class="text-[15px] font-bold text-[#1c1c19]">领养审核维度</h2>
            <span class="text-[10px] text-[#94492c] mt-0.5 bg-[#94492c]/5 px-2 py-0.5 rounded-full inline-block w-fit">完善以下信息可提升领养通过率和匹配度</span>
          </div>
        </div>

        <div class="rounded-2xl bg-[#94492c]/5 p-3 space-y-3">
          <div class="flex items-center justify-between">
            <div>
              <h3 class="text-[13px] font-bold text-[#1c1c19]">推荐偏好</h3>
              <p class="mt-0.5 text-[10px] text-stone-500">结构化字段会直接参与宠物匹配分计算</p>
            </div>
          </div>
          <div class="grid grid-cols-2 gap-2">
            <button type="button" class="preference-card" @click="openPreferenceSheet('preferredSpecies')">
              <span class="preference-label">偏好物种</span>
              <strong>{{ preferenceLabel('preferredSpecies') }}</strong>
            </button>
            <button type="button" class="preference-card" @click="openPreferenceSheet('preferredSize')">
              <span class="preference-label">偏好体型</span>
              <strong>{{ preferenceLabel('preferredSize') }}</strong>
            </button>
            <button type="button" class="preference-card" @click="openPreferenceSheet('activityLevel')">
              <span class="preference-label">活动量</span>
              <strong>{{ preferenceLabel('activityLevel') }}</strong>
            </button>
            <button type="button" class="preference-card" @click="openPreferenceSheet('petExperienceLevel')">
              <span class="preference-label">养宠经验</span>
              <strong>{{ preferenceLabel('petExperienceLevel') }}</strong>
            </button>
            <button type="button" class="preference-card" @click="openPreferenceSheet('housingType')">
              <span class="preference-label">住房类型</span>
              <strong>{{ preferenceLabel('housingType') }}</strong>
            </button>
            <button type="button" class="preference-card" @click="openPreferenceSheet('careTimeLevel')">
              <span class="preference-label">照护时间</span>
              <strong>{{ preferenceLabel('careTimeLevel') }}</strong>
            </button>
          </div>
        </div>
        
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-28">住房情况</span>
          <input v-model="profile.homeSize" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="如: 三室一厅自带院子" />
        </div>
        
        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-28">养宠经验</span>
          <input v-model="profile.petExperience" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="如: 有5年养猫经验" />
        </div>

        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-28">日常活动量</span>
          <input v-model="profile.dailyActivity" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="如: 周末经常徒步" />
        </div>

        <div class="flex items-center justify-between py-1 group">
          <span class="text-[14px] text-stone-600 flex-shrink-0 w-28">个人爱好</span>
          <input v-model="profile.hobbies" type="text" class="flex-1 text-right text-[15px] font-medium text-[#1c1c19] outline-none bg-transparent" placeholder="如: 看书、跑步" />
        </div>

        <!-- 开关 -->
        <div class="flex items-center justify-between py-2 border-t border-stone-50/50 mt-2">
          <span class="text-[14px] text-stone-600">家中有未成年儿童?</span>
          <label class="relative inline-flex items-center cursor-pointer">
            <input type="checkbox" v-model="profile.hasChildren" class="sr-only peer">
            <div class="w-11 h-6 bg-stone-200 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-[#94492c]"></div>
          </label>
        </div>

        <div class="flex items-center justify-between py-2">
          <span class="text-[14px] text-stone-600">家中有高龄老人?</span>
          <label class="relative inline-flex items-center cursor-pointer">
            <input type="checkbox" v-model="profile.hasElderly" class="sr-only peer">
            <div class="w-11 h-6 bg-stone-200 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-[#94492c]"></div>
          </label>
        </div>
      </div>
    </main>

    <ImageCropUploadSheet
      v-model:open="avatarUploaderOpen"
      module="USER_AVATAR"
      title="更换头像"
      description="头像将保存为清晰的正方形图片"
      crop-shape="circle"
      :output-width="512"
      :max-source-size-mb="5"
      @uploaded="onAvatarUploaded"
    />

    <DatePickerSheet
      v-model:open="birthDateSheetOpen"
      :model-value="profile.birthDate || ''"
      title="选择出生日期"
      description="左右滑动列表后点选日期，保存前仍可修改"
      min="1900-01-01"
      @confirm="onBirthDateConfirm"
      @clear="onBirthDateClear"
    />

    <Teleport to="body">
      <transition name="fade">
        <div
          v-if="genderSheetOpen || occupationSheetOpen || regionSheetOpen || preferenceSheetOpen"
          class="fixed inset-0 z-[100] bg-black/40 backdrop-blur-[2px]"
          @click="genderSheetOpen = false; occupationSheetOpen = false; regionSheetOpen = false; preferenceSheetOpen = false"
        ></div>
      </transition>

      <transition name="sheet">
        <section v-if="genderSheetOpen" class="fixed inset-x-0 bottom-0 z-[101] rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 shadow-[0_-20px_50px_rgba(28,28,25,0.18)]">
          <div class="mx-auto mb-4 h-1.5 w-12 rounded-full bg-stone-300"></div>
          <div class="mb-3 flex items-center justify-between">
            <h2 class="text-[18px] font-bold">选择性别</h2>
            <button class="flex h-9 w-9 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm border-none" @click="genderSheetOpen = false">
              <X class="h-5 w-5" />
            </button>
          </div>
          <div class="overflow-hidden rounded-2xl bg-white shadow-sm">
            <button
              v-for="item in genderOptions"
              :key="item.value"
              type="button"
              class="flex h-14 w-full items-center justify-between border-none bg-white px-4 text-left text-[15px] font-medium text-[#1c1c19] active:bg-stone-50"
              @click="selectGender(item.value)"
            >
              <span>{{ item.label }}</span>
              <Check v-if="profile.gender === item.value" class="h-5 w-5 text-[#94492c]" />
            </button>
          </div>
        </section>
      </transition>

      <transition name="sheet">
        <section v-if="occupationSheetOpen" class="fixed inset-x-0 bottom-0 z-[101] max-h-[82vh] overflow-y-auto rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 shadow-[0_-20px_50px_rgba(28,28,25,0.18)]">
          <div class="mx-auto mb-4 h-1.5 w-12 rounded-full bg-stone-300"></div>
          <div class="mb-3 flex items-start justify-between gap-4">
            <div>
              <h2 class="text-[18px] font-bold">选择职业</h2>
              <p class="mt-1 text-[12px] leading-5 text-stone-500">结构化职业更利于匹配照护时间和沟通节奏</p>
            </div>
            <button class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm border-none" @click="occupationSheetOpen = false">
              <X class="h-5 w-5" />
            </button>
          </div>
          <div class="overflow-hidden rounded-2xl bg-white shadow-sm">
            <button
              v-for="item in occupationOptions"
              :key="item.value"
              type="button"
              class="flex min-h-16 w-full items-center justify-between gap-4 border-none bg-white px-4 py-3 text-left active:bg-stone-50"
              @click="selectOccupation(item.value)"
            >
              <span class="min-w-0">
                <span class="block text-[15px] font-bold text-[#1c1c19]">{{ item.label }}</span>
                <span class="mt-0.5 block text-[12px] leading-5 text-stone-500">{{ item.description }}</span>
              </span>
              <Check v-if="profile.occupation === item.value" class="h-5 w-5 shrink-0 text-[#94492c]" />
            </button>
          </div>
        </section>
      </transition>

      <transition name="sheet">
        <section v-if="regionSheetOpen" class="fixed inset-x-0 bottom-0 z-[101] flex h-[82vh] flex-col rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 shadow-[0_-20px_50px_rgba(28,28,25,0.18)]">
          <div class="mx-auto mb-4 h-1.5 w-12 rounded-full bg-stone-300"></div>
          <div class="mb-3 flex items-start justify-between gap-4">
            <div>
              <h2 class="text-[18px] font-bold">选择所在地区</h2>
              <p class="mt-1 text-[12px] leading-5 text-stone-500">省市会用于首页定位、同城推荐和机构距离排序</p>
            </div>
            <button class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm border-none" @click="regionSheetOpen = false">
              <X class="h-5 w-5" />
            </button>
          </div>

          <div class="mb-3 flex h-11 items-center rounded-2xl border border-stone-100 bg-white px-3 shadow-sm">
            <Search class="mr-2 h-4 w-4 text-stone-400" />
            <input
              v-model="regionSearchKeyword"
              type="text"
              class="min-w-0 flex-1 bg-transparent text-[14px] text-[#1c1c19] outline-none"
              placeholder="搜索省份或城市"
            />
          </div>

          <div class="grid min-h-0 flex-1 grid-cols-[38%_1fr] overflow-hidden rounded-2xl bg-white shadow-sm">
            <div class="overflow-y-auto border-r border-stone-50 bg-stone-50/70 py-2">
              <button
                v-for="item in visibleRegions"
                :key="item.code"
                type="button"
                class="w-full border-none px-3 py-3 text-left text-[13px] font-bold"
                :class="currentRegion?.name === item.name ? 'bg-white text-[#94492c]' : 'text-stone-500'"
                @click="selectProvince(item.name)"
              >
                {{ item.name }}
              </button>
            </div>
            <div class="overflow-y-auto p-2">
              <button
                v-for="city in visibleCities"
                :key="city.code"
                type="button"
                class="flex min-h-12 w-full items-center justify-between rounded-xl border-none bg-white px-3 text-left text-[14px] font-medium text-[#1c1c19] active:bg-stone-50"
                @click="selectCity(city.name)"
              >
                <span>{{ city.name }}</span>
                <Check v-if="profile.province === currentRegion?.name && profile.city === city.name" class="h-5 w-5 text-[#94492c]" />
              </button>
              <div v-if="!visibleCities.length" class="py-10 text-center text-[13px] text-stone-400">
                暂未匹配到城市
              </div>
            </div>
          </div>
        </section>
      </transition>

      <transition name="sheet">
        <section v-if="preferenceSheetOpen" class="fixed inset-x-0 bottom-0 z-[101] rounded-t-[28px] bg-[#fbfaf8] px-5 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 shadow-[0_-20px_50px_rgba(28,28,25,0.18)]">
          <div class="mx-auto mb-4 h-1.5 w-12 rounded-full bg-stone-300"></div>
          <div class="mb-3 flex items-start justify-between gap-4">
            <div>
              <h2 class="text-[18px] font-bold">{{ activePreferenceGroup.title }}</h2>
              <p class="mt-1 text-[12px] leading-5 text-stone-500">{{ activePreferenceGroup.description }}</p>
            </div>
            <button class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white text-stone-500 shadow-sm border-none" @click="preferenceSheetOpen = false">
              <X class="h-5 w-5" />
            </button>
          </div>
          <div class="overflow-hidden rounded-2xl bg-white shadow-sm">
            <button
              v-for="item in activePreferenceGroup.options"
              :key="String(item.value)"
              type="button"
              class="flex min-h-16 w-full items-center justify-between gap-4 border-none bg-white px-4 py-3 text-left active:bg-stone-50"
              @click="selectPreference(item.value)"
            >
              <span class="min-w-0">
                <span class="block text-[15px] font-bold text-[#1c1c19]">{{ item.label }}</span>
                <span v-if="item.description" class="mt-0.5 block text-[12px] leading-5 text-stone-500">{{ item.description }}</span>
              </span>
              <Check v-if="activePreferenceValue === item.value" class="h-5 w-5 shrink-0 text-[#94492c]" />
            </button>
          </div>
        </section>
      </transition>
    </Teleport>
  </div>
</template>

<style scoped>
* {
  -webkit-tap-highlight-color: transparent;
}
input::placeholder {
  color: #a8a29e; /* stone-400 */
}

.preference-card {
  display: flex;
  min-height: 4.25rem;
  flex-direction: column;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.35rem;
  border: 0;
  border-radius: 1rem;
  background: #ffffff;
  padding: 0.75rem;
  text-align: left;
  box-shadow: 0 1px 4px rgba(28, 28, 25, 0.04);
}

.preference-card:active {
  transform: scale(0.99);
}

.preference-label {
  color: #78716c;
  font-size: 0.7rem;
  font-weight: 700;
}

.preference-card strong {
  color: #94492c;
  font-size: 0.92rem;
  line-height: 1.2;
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
