<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowLeft,
  BadgeCheck,
  ChevronDown,
  ChevronRight,
  Database,
  Eye,
  EyeOff,
  FileText,
  Info,
  KeyRound,
  Loader2,
  LogOut,
  Mail,
  RefreshCw,
  Search,
  ShieldCheck,
  Smartphone,
  Trash2,
  UserRound,
  X
} from 'lucide-vue-next';
import PasswordResetSheet from '@/components/PasswordResetSheet.vue';
import JSEncrypt from 'jsencrypt';
import {
  bindAccountApi,
  changePasswordApi,
  getPublicKeyApi,
  getUserInfoApi,
  logoutApi,
  sendCodeApi
} from '@/api/auth';
import { showAliyunCaptcha } from '@/composables/useAliyunCaptcha';
import { useToast } from '@/composables/useToast';
import { countries } from '@/constants/countries';
import { useUserStore } from '@/stores/user';
import type { LoginAccountType, LoginResult } from '@/types/user';

type ConfirmAction = 'logout' | 'clear-cache' | null;
type InfoPanel = 'about' | 'privacy' | null;
type SecurityAction = 'phone' | 'email' | 'password' | null;

interface VerificationOption {
  type: LoginAccountType;
  account: string;
  countryCode?: string;
  label: string;
}

interface SecurityCodeTarget {
  key: string;
  payload: {
    accountType: LoginAccountType;
    account: string;
    countryCode?: string;
    scene: 'bind' | 'password';
    captchaVerifyParam?: string;
  };
}

const router = useRouter();
const userStore = useUserStore();
const { showToast } = useToast();

const syncing = ref(false);
const loggingOut = ref(false);
const clearingCache = ref(false);
const confirmAction = ref<ConfirmAction>(null);
const infoPanel = ref<InfoPanel>(null);
const securityAction = ref<SecurityAction>(null);
const securitySubmitting = ref(false);
const codeSending = ref(false);
const cacheSizeText = ref('计算中');
const showOldPassword = ref(false);
const showNewPassword = ref(false);
const countryPickerOpen = ref(false);
const countrySearchKeyword = ref('');
const resetSheetVisible = ref(false);
const codeCountdowns = ref<Record<string, number>>({});
const codeSentOnce = ref<Record<string, boolean>>({});
let countdownTimer: number | null = null;

const bindForm = ref({
  account: '',
  countryCode: '+86',
  code: ''
});

const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
  verificationAccountType: 'phone' as LoginAccountType,
  verificationAccount: '',
  countryCode: '+86',
  code: ''
});

const userInfo = computed(() => userStore.userInfo);
const appVersion = computed(() => import.meta.env.PACKAGE_VERSION || '1.0.0');
const isProfileCompleted = computed(() => !!userInfo.value?.profileCompleted);
const hasPassword = computed(() => userInfo.value?.passwordSet === 1);
const phoneText = computed(() => maskPhone(userInfo.value?.phone));
const emailText = computed(() => maskEmail(userInfo.value?.email));
const phoneBoundText = computed(() => userInfo.value?.phone ? (userInfo.value.phoneVerified === 1 ? '已验证' : '未验证') : '未绑定');
const emailBoundText = computed(() => userInfo.value?.email ? (userInfo.value.emailVerified === 1 ? '已验证' : '未验证') : '未绑定');
const accountStatusText = computed(() => {
  if (userInfo.value?.status === 1) return '正常';
  if (userInfo.value?.status === 2) return '已锁定';
  if (userInfo.value?.status === 0) return '已停用';
  return '未知';
});

const confirmTitle = computed(() => {
  if (confirmAction.value === 'logout') return '退出当前账号';
  if (confirmAction.value === 'clear-cache') return '清理本地缓存？';
  return '';
});

const confirmDescription = computed(() => {
  if (confirmAction.value === 'logout') return '后端登录态和本机 token 都会清除，下次进入需要重新登录。';
  if (confirmAction.value === 'clear-cache') return '会清理临时页面缓存和浏览器 Cache Storage，保留当前登录态。';
  return '';
});

const infoTitle = computed(() => infoPanel.value === 'privacy' ? '服务协议与隐私说明' : '关于益宠家园');
const securityTitle = computed(() => {
  if (securityAction.value === 'phone') return userInfo.value?.phone ? '更换手机号' : '绑定手机号';
  if (securityAction.value === 'email') return userInfo.value?.email ? '更换邮箱' : '绑定邮箱';
  return hasPassword.value ? '修改登录密码' : '设置登录密码';
});

const verificationOptions = computed<VerificationOption[]>(() => {
  const options: VerificationOption[] = [];
  if (userInfo.value?.phone && userInfo.value.phoneVerified === 1) {
    options.push({
      type: 'phone',
      account: userInfo.value.phone,
      countryCode: '+86',
      label: `手机 ${maskPhone(userInfo.value.phone)}`
    });
  }
  if (userInfo.value?.email && userInfo.value.emailVerified === 1) {
    options.push({
      type: 'email',
      account: userInfo.value.email,
      label: `邮箱 ${maskEmail(userInfo.value.email)}`
    });
  }
  return options;
});

const selectedVerificationLabel = computed(() => {
  const option = verificationOptions.value.find(item => item.type === passwordForm.value.verificationAccountType);
  return option?.label || '请选择验证方式';
});

const selectedCountryName = computed(() => {
  const matched = countries.filter(country => country.code === bindForm.value.countryCode);
  if (matched.length > 1) return `${matched[0]?.name}/${matched[1]?.name}`;
  return matched[0]?.name || '国家/地区';
});
const filteredCountries = computed(() => {
  const keyword = countrySearchKeyword.value.trim().toLowerCase();
  if (!keyword) return countries;
  return countries.filter((country) => {
    return country.name.toLowerCase().includes(keyword)
      || country.code.includes(keyword)
      || country.iso2.toLowerCase().includes(keyword);
  });
});

const currentCodeKey = computed(() => buildCodeTarget(false)?.key || '');
const currentCountdown = computed(() => currentCodeKey.value ? (codeCountdowns.value[currentCodeKey.value] || 0) : 0);
const currentHasSentOnce = computed(() => currentCodeKey.value ? !!codeSentOnce.value[currentCodeKey.value] : false);

const goBack = () => {
  router.back();
};

const goProfile = () => {
  router.push('/my/profile');
};

const withCaptcha = async (): Promise<string | null> => {
  if (import.meta.env.DEV && import.meta.env.VITE_USE_REAL_CAPTCHA !== 'true') {
    return 'dev-captcha';
  }

  const sceneId = import.meta.env.VITE_ALIYUN_CAPTCHA_SCENE_ID;
  const prefix = import.meta.env.VITE_ALIYUN_CAPTCHA_PREFIX;

  if (!sceneId || !prefix) {
    showToast({ message: '缺少阿里云验证码配置', type: 'warning' });
    return null;
  }

  const res = await showAliyunCaptcha(sceneId, prefix);
  if (!res.ok || !res.captchaVerifyParam) {
    showToast({ message: res.errorMessage || '请先完成安全验证', type: 'warning' });
    return null;
  }

  return res.captchaVerifyParam;
};

const syncAccount = async (silent = false) => {
  if (syncing.value) return;
  syncing.value = true;
  try {
    const res = await getUserInfoApi();
    if (res.code === 0 && res.data?.user) {
      applyAccountSnapshot(res.data);
      if (!silent) showToast({ message: '账号状态已刷新', type: 'success' });
      return;
    }
    if (!silent) showToast({ message: res.msg || '刷新失败', type: 'error' });
  } catch (error) {
    console.error('刷新账号状态失败', error);
  } finally {
    syncing.value = false;
  }
};

const applyAccountSnapshot = (data: Pick<LoginResult, 'user' | 'roles' | 'permissions'>) => {
  userStore.setAccountSnapshot({
    user: data.user,
    roles: data.roles || [],
    permissions: data.permissions || []
  });
};

const openConfirm = (action: ConfirmAction) => {
  confirmAction.value = action;
};

const closeConfirm = () => {
  if (loggingOut.value || clearingCache.value) return;
  confirmAction.value = null;
};

const openSecuritySheet = (action: Exclude<SecurityAction, null>) => {
  if (action === 'password' && !hasPassword.value && verificationOptions.value.length === 0) {
    showToast({ message: '请先绑定并验证手机号或邮箱，再设置登录密码', type: 'warning' });
    return;
  }

  const phoneParts = splitPhoneWithCountry(userInfo.value?.phone);
  securityAction.value = action;
  securitySubmitting.value = false;
  codeSending.value = false;
  countryPickerOpen.value = false;
  countrySearchKeyword.value = '';
  bindForm.value = {
    account: action === 'phone' ? phoneParts.nationalNumber : (action === 'email' ? userInfo.value?.email || '' : ''),
    countryCode: phoneParts.countryCode,
    code: ''
  };
  passwordForm.value = {
    oldPassword: '',
    newPassword: '',
    confirmPassword: '',
    verificationAccountType: verificationOptions.value[0]?.type || 'phone',
    verificationAccount: verificationOptions.value[0]?.account || '',
    countryCode: verificationOptions.value[0]?.countryCode || '+86',
    code: ''
  };
};

const closeSecuritySheet = () => {
  if (securitySubmitting.value || codeSending.value) return;
  countryPickerOpen.value = false;
  countrySearchKeyword.value = '';
  securityAction.value = null;
};

const selectVerificationOption = (option: VerificationOption) => {
  passwordForm.value.verificationAccountType = option.type;
  passwordForm.value.verificationAccount = option.account;
  passwordForm.value.countryCode = option.countryCode || '+86';
  passwordForm.value.code = '';
};

const selectCountry = (countryCode: string) => {
  bindForm.value.countryCode = countryCode;
  countryPickerOpen.value = false;
  countrySearchKeyword.value = '';
};

const openResetPasswordSheet = () => {
  if (verificationOptions.value.length === 0) {
    showToast({ message: '请先绑定并验证手机号或邮箱，再重置密码', type: 'warning' });
    return;
  }
  securityAction.value = null;
  countryPickerOpen.value = false;
  countrySearchKeyword.value = '';
  resetSheetVisible.value = true;
};

const handleResetPasswordSuccess = async () => {
  resetSheetVisible.value = false;
  await syncAccount(true);
};

const runConfirmedAction = async () => {
  if (confirmAction.value === 'logout') {
    await handleLogout();
  } else if (confirmAction.value === 'clear-cache') {
    await clearLocalCache();
  }
};

const sendSecurityCode = async () => {
  if (currentCountdown.value > 0 || codeSending.value) return;

  const target = buildCodeTarget(true);
  if (!target) return;

  const captchaVerifyParam = await withCaptcha();
  if (!captchaVerifyParam) return;

  codeSending.value = true;
  try {
    const res = await sendCodeApi({
      ...target.payload,
      captchaVerifyParam
    });
    if (res.data?.debugCode) {
      console.info('dev security code:', res.data.debugCode);
    }
    showToast({ message: '验证码已发送', type: 'success' });
    startCodeCountdown(target.key, res.data?.resendAfter || 60);
  } catch (error) {
    console.error('发送验证码失败', error);
  } finally {
    codeSending.value = false;
  }
};

const submitSecurity = async () => {
  if (securitySubmitting.value) return;
  if (securityAction.value === 'phone' || securityAction.value === 'email') {
    await submitAccountBinding(securityAction.value);
  } else if (securityAction.value === 'password') {
    await submitPasswordChange();
  }
};

const submitAccountBinding = async (type: LoginAccountType) => {
  if (!validateBindForm(type)) return;

  securitySubmitting.value = true;
  try {
    const res = await bindAccountApi({
      accountType: type,
      account: bindForm.value.account.trim(),
      countryCode: type === 'phone' ? bindForm.value.countryCode.trim() : undefined,
      code: bindForm.value.code.trim()
    });
    applyAccountSnapshot(res.data);
    securityAction.value = null;
    showToast({ message: type === 'phone' ? '手机号已更新' : '邮箱已更新', type: 'success' });
  } catch (error) {
    console.error('绑定账号失败', error);
  } finally {
    securitySubmitting.value = false;
  }
};

const submitPasswordChange = async () => {
  if (!validatePasswordForm()) return;

  const captchaVerifyParam = await withCaptcha();
  if (!captchaVerifyParam) return;

  securitySubmitting.value = true;
  try {
    // RSA 加密密码
    const { data: publicKey } = await getPublicKeyApi();
    const encryptor = new JSEncrypt();
    encryptor.setPublicKey(publicKey);
    const encryptedOld: string | undefined = hasPassword.value && passwordForm.value.oldPassword
      ? encryptor.encrypt(passwordForm.value.oldPassword) || undefined
      : undefined;
    const encryptedNew = encryptor.encrypt(passwordForm.value.newPassword);
    if (!encryptedNew || (hasPassword.value && passwordForm.value.oldPassword && !encryptedOld)) {
      showToast({ message: '密码加密失败，请重试', type: 'error' });
      return;
    }

    const payload = hasPassword.value
      ? {
          oldPassword: encryptedOld,
          newPassword: encryptedNew!,
          encrypted: true,
          captchaVerifyParam
        }
      : {
          newPassword: encryptedNew!,
          encrypted: true,
          verificationAccountType: passwordForm.value.verificationAccountType,
          verificationAccount: passwordForm.value.verificationAccount,
          countryCode: passwordForm.value.verificationAccountType === 'phone' ? passwordForm.value.countryCode : undefined,
          code: passwordForm.value.code.trim(),
          captchaVerifyParam
        };
    const res = await changePasswordApi(payload);
    applyAccountSnapshot(res.data);
    securityAction.value = null;
    showToast({ message: hasPassword.value ? '登录密码已修改' : '登录密码已设置', type: 'success' });
  } catch (error) {
    console.error('更新密码失败', error);
  } finally {
    securitySubmitting.value = false;
  }
};

const buildCodeTarget = (validate = true): SecurityCodeTarget | null => {
  if (securityAction.value === 'phone' || securityAction.value === 'email') {
    if (validate && !validateAccount(securityAction.value, bindForm.value.account)) return null;
    if (!bindForm.value.account.trim()) return null;
    const account = bindForm.value.account.trim();
    const countryCode = securityAction.value === 'phone' ? bindForm.value.countryCode.trim() : undefined;
    return {
      key: ['bind', securityAction.value, countryCode || '', account.toLowerCase()].join(':'),
      payload: {
        accountType: securityAction.value,
        account,
        countryCode,
        scene: 'bind'
      }
    };
  }

  if (securityAction.value === 'password' && !hasPassword.value) {
    if (!passwordForm.value.verificationAccount) {
      if (validate) showToast({ message: '请选择验证方式', type: 'warning' });
      return null;
    }
    const countryCode = passwordForm.value.verificationAccountType === 'phone' ? passwordForm.value.countryCode : undefined;
    return {
      key: ['password', passwordForm.value.verificationAccountType, countryCode || '', passwordForm.value.verificationAccount.toLowerCase()].join(':'),
      payload: {
        accountType: passwordForm.value.verificationAccountType,
        account: passwordForm.value.verificationAccount,
        countryCode,
        scene: 'password'
      }
    };
  }

  return null;
};

const startCodeCountdown = (key: string, seconds: number) => {
  codeCountdowns.value = {
    ...codeCountdowns.value,
    [key]: seconds
  };
  codeSentOnce.value = {
    ...codeSentOnce.value,
    [key]: true
  };

  if (countdownTimer) return;
  countdownTimer = window.setInterval(() => {
    const next: Record<string, number> = {};
    Object.entries(codeCountdowns.value).forEach(([itemKey, value]) => {
      const left = value - 1;
      if (left > 0) {
        next[itemKey] = left;
      }
    });
    codeCountdowns.value = next;
    if (Object.keys(next).length === 0 && countdownTimer) {
      clearInterval(countdownTimer);
      countdownTimer = null;
    }
  }, 1000);
};

const validateBindForm = (type: LoginAccountType) => {
  if (!validateAccount(type, bindForm.value.account)) return false;
  if (!bindForm.value.code.trim()) {
    showToast({ message: '请输入验证码', type: 'warning' });
    return false;
  }
  return true;
};

const validatePasswordForm = () => {
  if (hasPassword.value && !passwordForm.value.oldPassword) {
    showToast({ message: '请输入当前登录密码', type: 'warning' });
    return false;
  }
  if (passwordForm.value.newPassword.length < 6 || passwordForm.value.newPassword.length > 72) {
    showToast({ message: '新密码长度需为 6-72 位', type: 'warning' });
    return false;
  }
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    showToast({ message: '两次输入的新密码不一致', type: 'warning' });
    return false;
  }
  if (!hasPassword.value && !passwordForm.value.code.trim()) {
    showToast({ message: '请输入验证码', type: 'warning' });
    return false;
  }
  return true;
};

const validateAccount = (type: LoginAccountType, value: string) => {
  const account = value.trim();
  if (!account) {
    showToast({ message: type === 'phone' ? '请输入手机号' : '请输入邮箱', type: 'warning' });
    return false;
  }
  if (type === 'phone' && !/^\+?\d[\d\s-]{5,18}$/.test(account)) {
    showToast({ message: '手机号格式不正确', type: 'warning' });
    return false;
  }
  if (type === 'email' && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(account)) {
    showToast({ message: '邮箱格式不正确', type: 'warning' });
    return false;
  }
  return true;
};

const splitPhoneWithCountry = (value?: string | null) => {
  if (!value) {
    return {
      countryCode: '+86',
      nationalNumber: ''
    };
  }

  const compact = value.replaceAll(/[^\d+]/g, '');
  const matchedCountry = [...countries]
    .sort((left, right) => right.code.length - left.code.length)
    .find(country => compact.startsWith(country.code));

  if (!matchedCountry) {
    return {
      countryCode: '+86',
      nationalNumber: compact.replace(/^\+86/, '')
    };
  }

  return {
    countryCode: matchedCountry.code,
    nationalNumber: compact.slice(matchedCountry.code.length)
  };
};

const handleLogout = async () => {
  if (loggingOut.value) return;
  loggingOut.value = true;
  const refreshToken = userStore.refreshToken;
  try {
    await logoutApi(refreshToken);
  } catch (error) {
    console.warn('后端退出登录失败，继续清理本地登录态', error);
  } finally {
    userStore.logout();
    loggingOut.value = false;
    confirmAction.value = null;
    showToast({ message: '已退出登录', type: 'success' });
    router.replace('/login');
  }
};

const clearLocalCache = async () => {
  if (clearingCache.value) return;
  clearingCache.value = true;
  try {
    sessionStorage.clear();
    clearLocalStorageExcept(['user', 'pet-rescue-settings']);
    if ('caches' in window) {
      const keys = await caches.keys();
      await Promise.all(keys.map(key => caches.delete(key)));
    }
    cacheSizeText.value = '0 KB';
    await syncAccount(true);
    showToast({ message: '本地缓存已清理', type: 'success' });
  } catch (error) {
    console.error('清理缓存失败', error);
    showToast({ message: '清理失败，请稍后重试', type: 'error' });
  } finally {
    clearingCache.value = false;
    confirmAction.value = null;
  }
};

const calculateCacheSize = () => {
  let size = 0;
  size += storageSize(localStorage);
  size += storageSize(sessionStorage);
  cacheSizeText.value = formatBytes(size);
};

const maskPhone = (value?: string | null) => {
  if (!value) return '未绑定';
  if (value.length <= 7) return value;
  return `${value.slice(0, 3)}****${value.slice(-4)}`;
};

const maskEmail = (value?: string | null) => {
  if (!value) return '未绑定';
  const [name, domain] = value.split('@');
  if (!name || !domain) return value;
  return `${name.slice(0, 2)}***@${domain}`;
};

const storageSize = (storage: Storage) => {
  let total = 0;
  for (let index = 0; index < storage.length; index += 1) {
    const key = storage.key(index);
    if (!key) continue;
    total += key.length + (storage.getItem(key)?.length || 0);
  }
  return total * 2;
};

const clearLocalStorageExcept = (reservedKeys: string[]) => {
  const reserved = new Set(reservedKeys);
  Object.keys(localStorage).forEach((key) => {
    if (!reserved.has(key)) {
      localStorage.removeItem(key);
    }
  });
};

const formatBytes = (bytes: number) => {
  if (bytes < 1024) return `${bytes} B`;
  const kb = bytes / 1024;
  if (kb < 1024) return `${kb.toFixed(1)} KB`;
  return `${(kb / 1024).toFixed(1)} MB`;
};

onMounted(() => {
  calculateCacheSize();
  syncAccount(true);
});

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer);
    countdownTimer = null;
  }
});
</script>

<template>
  <div class="min-h-screen bg-[#f8f9fa] pb-10 font-sans text-[#1c1c19]">
    <header class="sticky top-0 z-50 flex h-14 items-center bg-white px-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.05)]">
      <button type="button" @click="goBack" class="flex h-10 w-10 items-center justify-start border-none bg-transparent text-stone-600 active:opacity-50">
        <ArrowLeft class="h-6 w-6" />
      </button>
      <h1 class="flex-1 pl-2 text-center text-[17px] font-bold">设置中心</h1>
      <button type="button" class="flex h-10 w-10 items-center justify-end border-none bg-transparent text-stone-500 active:opacity-60" :disabled="syncing" @click="syncAccount()">
        <Loader2 v-if="syncing" class="h-5 w-5 animate-spin" />
        <RefreshCw v-else class="h-5 w-5" />
      </button>
    </header>

    <main class="space-y-5 px-4 py-6">
      <section class="rounded-2xl bg-white p-4 shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)]">
        <div class="flex items-center gap-3">
          <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#94492c]/10 text-[#94492c]">
            <UserRound class="h-5 w-5" />
          </div>
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-2">
              <h2 class="truncate text-[16px] font-bold">{{ userInfo?.username || '未登录用户' }}</h2>
              <span class="rounded-full px-2 py-0.5 text-[10px] font-bold" :class="userInfo?.status === 1 ? 'bg-emerald-50 text-emerald-600' : 'bg-stone-100 text-stone-500'">{{ accountStatusText }}</span>
            </div>
            <p class="mt-1 text-[12px] text-stone-400">UID: {{ userInfo?.id || '--' }}</p>
          </div>
          <button type="button" class="flex items-center gap-1 rounded-full border-none bg-stone-50 px-3 py-2 text-[12px] font-bold text-stone-600 active:bg-stone-100" @click="goProfile">
            资料
            <ChevronRight class="h-3.5 w-3.5" />
          </button>
        </div>
      </section>

      <section class="setting-group">
        <button type="button" class="setting-row" @click="goProfile">
          <span class="setting-icon bg-[#94492c]/10 text-[#94492c]"><BadgeCheck class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">个人资料完整度</span>
            <span class="setting-desc">影响我的页面展示、推荐匹配和用户中心缓存</span>
          </span>
          <span class="setting-value">{{ isProfileCompleted ? '已完善' : '待完善' }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
      </section>

      <section class="setting-group">
        <button type="button" class="setting-row" @click="openSecuritySheet('phone')">
          <span class="setting-icon bg-sky-50 text-sky-600"><Smartphone class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">手机号</span>
            <span class="setting-desc">{{ phoneText }}</span>
          </span>
          <span class="setting-value">{{ phoneBoundText }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
        <button type="button" class="setting-row" @click="openSecuritySheet('email')">
          <span class="setting-icon bg-amber-50 text-amber-600"><Mail class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">邮箱</span>
            <span class="setting-desc">{{ emailText }}</span>
          </span>
          <span class="setting-value">{{ emailBoundText }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
        <button type="button" class="setting-row" @click="openSecuritySheet('password')">
          <span class="setting-icon bg-stone-100 text-stone-600"><KeyRound class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">登录密码</span>
            <span class="setting-desc">{{ hasPassword ? '用于密码登录，修改时需要校验旧密码' : '验证码注册用户可补充设置登录密码' }}</span>
          </span>
          <span class="setting-value">{{ hasPassword ? '已设置' : '未设置' }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
      </section>

      <section class="setting-group">
        <button type="button" class="setting-row" @click="syncAccount()">
          <span class="setting-icon bg-emerald-50 text-emerald-600"><ShieldCheck class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">刷新账号状态</span>
            <span class="setting-desc">重新拉取登录用户、角色和权限信息</span>
          </span>
          <Loader2 v-if="syncing" class="h-4 w-4 animate-spin text-stone-400" />
          <ChevronRight v-else class="h-4 w-4 text-stone-300" />
        </button>
        <button type="button" class="setting-row" @click="openConfirm('clear-cache')">
          <span class="setting-icon bg-orange-50 text-orange-600"><Database class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">清理本地缓存</span>
            <span class="setting-desc">保留登录态，只清理临时缓存</span>
          </span>
          <span class="setting-value">{{ cacheSizeText }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
      </section>

      <section class="setting-group">
        <button type="button" class="setting-row" @click="infoPanel = 'privacy'">
          <span class="setting-icon bg-stone-100 text-stone-600"><FileText class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">服务协议与隐私说明</span>
            <span class="setting-desc">查看本项目的基础说明</span>
          </span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
        <button type="button" class="setting-row" @click="infoPanel = 'about'">
          <span class="setting-icon bg-stone-100 text-stone-600"><Info class="h-4 w-4" /></span>
          <span class="setting-main">
            <span class="setting-title">关于益宠家园</span>
            <span class="setting-desc">毕业设计演示版本</span>
          </span>
          <span class="setting-value">v{{ appVersion }}</span>
          <ChevronRight class="h-4 w-4 text-stone-300" />
        </button>
      </section>

      <button
        type="button"
        @click="openConfirm('logout')"
        class="mt-10 flex h-14 w-full items-center justify-center gap-2 rounded-2xl border-none bg-white text-[15px] font-bold text-[#eb4d4b] shadow-[0_2px_10px_-4px_rgba(0,0,0,0.02)] transition-colors active:bg-red-50"
      >
        <LogOut class="h-5 w-5" />
        <span>退出登录</span>
      </button>
    </main>

    <Teleport to="body">
      <transition name="fade">
        <div v-if="confirmAction || infoPanel || securityAction" class="fixed inset-0 z-[100] bg-black/40 backdrop-blur-[2px]" @click="confirmAction ? closeConfirm() : securityAction ? closeSecuritySheet() : infoPanel = null"></div>
      </transition>

      <transition name="sheet">
        <section v-if="confirmAction" class="bottom-sheet">
          <div class="sheet-handle"></div>
          <h2 class="text-[18px] font-bold">{{ confirmTitle }}</h2>
          <p class="mt-2 text-[13px] leading-6 text-stone-500">{{ confirmDescription }}</p>
          <div class="mt-5 grid grid-cols-2 gap-3">
            <button type="button" class="sheet-secondary" @click="closeConfirm">取消</button>
            <button type="button" class="sheet-primary danger" @click="runConfirmedAction">
              <Loader2 v-if="loggingOut || clearingCache" class="h-4 w-4 animate-spin" />
              <Trash2 v-else-if="confirmAction === 'clear-cache'" class="h-4 w-4" />
              <LogOut v-else class="h-4 w-4" />
              确认
            </button>
          </div>
        </section>
      </transition>

      <transition name="sheet">
        <section v-if="securityAction" class="bottom-sheet">
          <div class="sheet-handle"></div>
          <div class="mb-4 flex items-center justify-between">
            <div>
              <h2 class="text-[18px] font-bold">{{ securityTitle }}</h2>
              <p class="mt-1 text-[12px] text-stone-400">验证码会发送到你填写或已绑定的账号</p>
            </div>
            <button type="button" class="close-button" @click="closeSecuritySheet">
              <X class="h-5 w-5" />
            </button>
          </div>

          <div v-if="securityAction === 'phone' || securityAction === 'email'" class="space-y-3">
            <div v-if="securityAction === 'phone'" class="phone-field">
              <div class="relative">
                <button type="button" class="country-select" @click.stop="countryPickerOpen = !countryPickerOpen">
                  <span class="country-code">{{ bindForm.countryCode }}</span>
                  <ChevronDown class="h-3.5 w-3.5 transition-transform" :class="{ 'rotate-180': countryPickerOpen }" />
                </button>
                <transition name="fade">
                  <div v-if="countryPickerOpen" class="country-menu">
                    <div class="country-search">
                      <Search class="h-3.5 w-3.5 shrink-0 text-stone-400" />
                      <input
                        v-model="countrySearchKeyword"
                        type="text"
                        class="country-search-input"
                        placeholder="搜索国家或区号"
                        @click.stop
                      />
                    </div>
                    <button
                      v-for="country in filteredCountries"
                      :key="`${country.iso2}-${country.code}`"
                      type="button"
                      class="country-option"
                      @click="selectCountry(country.code)"
                    >
                      <span class="truncate">{{ country.name }}</span>
                      <span class="text-stone-400">{{ country.code }}</span>
                    </button>
                    <div v-if="!filteredCountries.length" class="px-3 py-6 text-center text-[12px] text-stone-400">
                      没有匹配的国家或区号
                    </div>
                  </div>
                </transition>
              </div>
              <input
                v-model="bindForm.account"
                class="form-input compact"
                :placeholder="`${selectedCountryName}手机号`"
                inputmode="tel"
                autocomplete="tel"
                @focus="countryPickerOpen = false"
              />
            </div>
            <input v-else v-model="bindForm.account" class="form-input h-12" placeholder="请输入邮箱" inputmode="email" autocomplete="email" />
            <div class="action-field">
              <input v-model="bindForm.code" class="form-input" placeholder="请输入验证码" inputmode="numeric" maxlength="6" />
              <button type="button" class="code-button" :disabled="currentCountdown > 0 || codeSending" @click="sendSecurityCode">
                <Loader2 v-if="codeSending" class="h-4 w-4 animate-spin" />
                <span v-else-if="currentCountdown > 0">{{ currentCountdown }}s</span>
                <span v-else>{{ currentHasSentOnce ? '重新获取' : '获取验证码' }}</span>
              </button>
            </div>
          </div>

          <div v-else class="space-y-3">
            <template v-if="hasPassword">
              <div class="form-row">
                <input v-model="passwordForm.oldPassword" :type="showOldPassword ? 'text' : 'password'" class="form-input" placeholder="当前登录密码" autocomplete="current-password" />
                <button type="button" class="icon-toggle" @click="showOldPassword = !showOldPassword">
                  <Eye v-if="showOldPassword" class="h-4 w-4" />
                  <EyeOff v-else class="h-4 w-4" />
                </button>
              </div>
              <button type="button" class="reset-link" @click="openResetPasswordSheet">
                忘记当前密码？通过已验证手机号或邮箱重置
              </button>
            </template>
            <div v-else class="rounded-2xl bg-white p-3">
              <p class="mb-2 text-[12px] font-bold text-stone-500">验证方式</p>
              <div class="grid gap-2" :class="verificationOptions.length > 1 ? 'grid-cols-2' : 'grid-cols-1'">
                <button
                  v-for="option in verificationOptions"
                  :key="option.type"
                  type="button"
                  class="rounded-xl border px-3 py-2 text-left text-[12px] font-bold transition"
                  :class="passwordForm.verificationAccountType === option.type ? 'border-[#94492c] bg-[#94492c]/5 text-[#94492c]' : 'border-stone-100 bg-stone-50 text-stone-500'"
                  @click="selectVerificationOption(option)"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="mt-3 action-field">
                <input v-model="passwordForm.code" class="form-input" :placeholder="`发送到${selectedVerificationLabel}`" inputmode="numeric" maxlength="6" />
                <button type="button" class="code-button" :disabled="currentCountdown > 0 || codeSending" @click="sendSecurityCode">
                  <Loader2 v-if="codeSending" class="h-4 w-4 animate-spin" />
                  <span v-else-if="currentCountdown > 0">{{ currentCountdown }}s</span>
                  <span v-else>{{ currentHasSentOnce ? '重新获取' : '获取验证码' }}</span>
                </button>
              </div>
            </div>

            <div class="form-row">
              <input v-model="passwordForm.newPassword" :type="showNewPassword ? 'text' : 'password'" class="form-input" placeholder="新密码，至少 6 位" autocomplete="new-password" />
              <button type="button" class="icon-toggle" @click="showNewPassword = !showNewPassword">
                <Eye v-if="showNewPassword" class="h-4 w-4" />
                <EyeOff v-else class="h-4 w-4" />
              </button>
            </div>
            <input v-model="passwordForm.confirmPassword" type="password" class="form-input h-12" placeholder="再次输入新密码" autocomplete="new-password" />
          </div>

          <button type="button" class="sheet-primary mt-5 w-full" :disabled="securitySubmitting" @click="submitSecurity">
            <Loader2 v-if="securitySubmitting" class="h-4 w-4 animate-spin" />
            保存
          </button>
        </section>
      </transition>

      <transition name="sheet">
        <section v-if="infoPanel" class="bottom-sheet">
          <div class="sheet-handle"></div>
          <div class="mb-3 flex items-center justify-between">
            <h2 class="text-[18px] font-bold">{{ infoTitle }}</h2>
            <button type="button" class="close-button" @click="infoPanel = null">
              <X class="h-5 w-5" />
            </button>
          </div>
          <div class="rounded-2xl bg-white p-4 text-[13px] leading-7 text-stone-600 shadow-sm">
            <template v-if="infoPanel === 'privacy'">
              <p>本系统为社区流浪动物救助管理与服务智能平台，当前设置页展示账号、安全和本地缓存相关能力。</p>
              <p class="mt-2">个人资料、头像和推荐偏好会用于用户中心展示、领养资料和宠物推荐匹配。</p>
            </template>
            <template v-else>
              <p>益宠家园移动端网页，基于 Vue 3 + Spring Boot 构建，用于毕业设计演示。</p>
              <p class="mt-2">当前版本：v{{ appVersion }}</p>
            </template>
          </div>
        </section>
      </transition>
    </Teleport>

    <PasswordResetSheet
      :visible="resetSheetVisible"
      :account-options="verificationOptions"
      @close="resetSheetVisible = false"
      @success="handleResetPasswordSuccess"
    />
  </div>
</template>

<style scoped>
* {
  -webkit-tap-highlight-color: transparent;
}

input {
  font-size: 16px;
}

.setting-group {
  overflow: hidden;
  border-radius: 1rem;
  background: #ffffff;
  box-shadow: 0 2px 10px -4px rgba(0, 0, 0, 0.02);
}

.setting-row {
  display: flex;
  min-height: 4.25rem;
  width: 100%;
  align-items: center;
  gap: 0.75rem;
  border: 0;
  border-bottom: 1px solid #fafaf9;
  background: transparent;
  padding: 0.9rem 1rem;
  text-align: left;
  transition: background-color 0.16s ease;
}

.setting-row:last-child {
  border-bottom: 0;
}

.setting-row:active {
  background: #fafaf9;
}

.setting-icon {
  display: flex;
  height: 2rem;
  width: 2rem;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 0.85rem;
}

.setting-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 0.2rem;
}

.setting-title {
  color: #1c1c19;
  font-size: 0.94rem;
  font-weight: 700;
}

.setting-desc {
  overflow: hidden;
  color: #a8a29e;
  font-size: 0.75rem;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.setting-value {
  flex-shrink: 0;
  color: #a8a29e;
  font-size: 0.8rem;
  font-weight: 600;
}

.bottom-sheet {
  position: fixed;
  inset-inline: 0;
  bottom: 0;
  z-index: 101;
  border-radius: 28px 28px 0 0;
  background: #fbfaf8;
  padding: 0.75rem 1.25rem max(1rem, env(safe-area-inset-bottom));
  box-shadow: 0 -20px 50px rgba(28, 28, 25, 0.18);
}

.sheet-handle {
  width: 3rem;
  height: 0.375rem;
  margin: 0 auto 1rem;
  border-radius: 999px;
  background: #d6d3d1;
}

.sheet-secondary,
.sheet-primary {
  display: flex;
  height: 3rem;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  border: 0;
  border-radius: 1rem;
  font-size: 0.94rem;
  font-weight: 700;
  transition: transform 0.14s ease, opacity 0.14s ease;
}

.sheet-secondary {
  background: #ffffff;
  color: #57534e;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.sheet-primary {
  background: #94492c;
  color: #ffffff;
  box-shadow: 0 10px 25px rgba(148, 73, 44, 0.22);
}

.sheet-primary.danger {
  background: #eb4d4b;
  box-shadow: 0 10px 25px rgba(235, 77, 75, 0.22);
}

.sheet-primary:disabled {
  opacity: 0.65;
}

.sheet-secondary:active,
.sheet-primary:active {
  transform: scale(0.99);
}

.close-button {
  display: flex;
  height: 2.25rem;
  width: 2.25rem;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 999px;
  background: #ffffff;
  color: #78716c;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.form-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.phone-field,
.action-field {
  display: grid;
  align-items: center;
  gap: 0.5rem;
}

.phone-field {
  grid-template-columns: minmax(5.75rem, 0.42fr) minmax(0, 1fr);
}

.action-field {
  grid-template-columns: minmax(0, 1fr) 6.5rem;
}

.form-input,
.country-select {
  min-width: 0;
  height: 3rem;
  border: 0;
  border-radius: 1rem;
  background: #ffffff;
  color: #1c1c19;
  outline: none;
  padding: 0 0.9rem;
}

.form-input {
  width: 100%;
}

.form-input::placeholder,
.country-select::placeholder {
  color: #a8a29e;
}

.form-input.compact {
  padding-inline: 0.8rem;
}

.country-select {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: center;
  gap: 0.25rem;
  color: #94492c;
  font-weight: 800;
}

.country-code {
  max-width: 4.25rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.country-menu {
  position: absolute;
  left: 0;
  bottom: calc(100% + 0.5rem);
  z-index: 120;
  width: min(16rem, calc(100vw - 2.5rem));
  max-height: 16rem;
  overflow-y: auto;
  border: 1px solid #f5f5f4;
  border-radius: 1rem;
  background: #ffffff;
  padding: 0.4rem;
  box-shadow: 0 18px 45px rgba(28, 28, 25, 0.16);
}

.country-search {
  display: flex;
  height: 2.4rem;
  align-items: center;
  gap: 0.5rem;
  border-radius: 0.8rem;
  background: #fafaf9;
  padding: 0 0.65rem;
}

.country-search-input {
  min-width: 0;
  flex: 1;
  border: 0;
  background: transparent;
  color: #1c1c19;
  font-size: 0.82rem;
  outline: none;
}

.country-option {
  display: flex;
  min-height: 2.7rem;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  border: 0;
  border-radius: 0.8rem;
  background: transparent;
  padding: 0 0.75rem;
  color: #1c1c19;
  font-size: 0.86rem;
  font-weight: 700;
  text-align: left;
}

.country-option:active {
  background: #fafaf9;
}

.code-button,
.icon-toggle {
  display: flex;
  height: 3rem;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 1rem;
  background: #94492c;
  color: #ffffff;
  font-size: 0.78rem;
  font-weight: 700;
}

.code-button {
  width: 100%;
}

.code-button:disabled {
  opacity: 0.55;
}

.icon-toggle {
  width: 3rem;
  background: #ffffff;
  color: #78716c;
}

.reset-link {
  width: 100%;
  border: 0;
  border-radius: 1rem;
  background: #ffffff;
  padding: 0.85rem 1rem;
  color: #94492c;
  font-size: 0.82rem;
  font-weight: 800;
  text-align: left;
}

.reset-link:active {
  background: #fafaf9;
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
