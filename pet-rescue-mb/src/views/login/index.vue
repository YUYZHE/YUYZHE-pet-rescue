<script setup lang="ts">
import { computed, ref } from 'vue';
import {
  ArrowLeft,
  Eye,
  EyeOff,
  Lock,
  Mail,
  ShieldCheck
} from 'lucide-vue-next';
import { useRoute, useRouter } from 'vue-router';
import CountryDropdown from '@/components/CountryDropdown.vue';
import PasswordResetSheet from '@/components/PasswordResetSheet.vue';
import AgreementFooter from '@/components/AgreementFooter.vue';
import { useCountdown } from '@/composables/useCountdown';
import { useToast } from '@/composables/useToast';
import { showAliyunCaptcha } from '@/composables/useAliyunCaptcha';
import JSEncrypt from 'jsencrypt';
import { getPublicKeyApi, loginByCodeApi, loginByPasswordApi, sendCodeApi } from '@/api/auth';
import { useUserStore } from '@/stores/user';
import type { AuthMode, LoginAccountType } from '@/types/user';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();
const { showToast } = useToast();

const loginType = ref<LoginAccountType>('phone');
const selectedCountryCode = ref('+86');
const isDropdownOpen = ref(false);
const authMode = ref<AuthMode>('code');
const account = ref('');
const code = ref('');
const password = ref('');
const showPassword = ref(false);
const agreed = ref(false);
const submitting = ref(false);
const resetSheetVisible = ref(false);

const { countdown, hasSentOnce, startCountdown } = useCountdown(60);

const accountType = computed(() => loginType.value);
const accountPlaceholder = computed(() => loginType.value === 'phone' ? '请输入手机号' : '请输入邮箱');
const codeFontSize = computed(() => {
  const len = selectedCountryCode.value.length;
  if (len <= 3) return '13px';
  if (len === 4) return '11px';
  return '9px';
});

const onSelectEmail = () => {
  loginType.value = 'email';
  isDropdownOpen.value = false;
};

const onSelectCountry = (countryCode: string) => {
  loginType.value = 'phone';
  selectedCountryCode.value = countryCode;
  isDropdownOpen.value = false;
};

const toggleAuthMode = () => {
  authMode.value = authMode.value === 'code' ? 'password' : 'code';
};

const goBack = () => {
  router.back();
};

const openResetSheet = () => {
  resetSheetVisible.value = true;
};

const handleResetSuccess = (payload: { accountType: LoginAccountType; account: string; countryCode?: string }) => {
  loginType.value = payload.accountType;
  account.value = payload.account;
  selectedCountryCode.value = payload.countryCode || '+86';
  authMode.value = 'password';
  password.value = '';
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

  // 注意：这里返回的是阿里云特有的加密字符串
  return res.captchaVerifyParam;
};


const requireAccount = () => {
  if (!account.value.trim()) {
    showToast({ message: '请输入账号', type: 'warning' });
    return false;
  }
  return true;
};

const onSendCode = async () => {
  if (!requireAccount() || countdown.value > 0) return;

  const captchaVerifyParam = await withCaptcha();
  if (!captchaVerifyParam) return;

  try {
    const res = await sendCodeApi({
      accountType: accountType.value,
      account: account.value.trim(),
      countryCode: loginType.value === 'phone' ? selectedCountryCode.value : undefined,
      scene: 'login',
      captchaVerifyParam // 只传这一个字段（对应阿里云规范）
    });
    if (res.data?.debugCode) {
      console.info('dev auth code:', res.data.debugCode);
      showToast({ message: `本地验证码：${res.data.debugCode}`, type: 'info' });
    }
    showToast({ message: '验证码已发送', type: 'success' });
    startCountdown();
  } catch (error) {
    console.error('send code failed:', error);
  }
};

const handleLogin = async () => {
  if (!agreed.value) {
    showToast({ message: '请先阅读并同意用户协议和隐私政策', type: 'warning' });
    return;
  }
  if (!requireAccount()) return;

  try {
    submitting.value = true;
    if (authMode.value === 'code') {
      if (!code.value.trim()) {
        showToast({ message: '请输入验证码', type: 'warning' });
        return;
      }
      const res = await loginByCodeApi({
        accountType: accountType.value,
        account: account.value.trim(),
        countryCode: loginType.value === 'phone' ? selectedCountryCode.value : undefined,
        code: code.value.trim(),
        agreementAccepted: agreed.value,
        agreementVersion: '2026-04-19',
        clientType: 'APP'
      });
      userStore.setLoginInfo(res.data);
    } else {
      if (!password.value) {
        showToast({ message: '请输入登录密码', type: 'warning' });
        return;
      }
      const captchaVerifyParam = await withCaptcha();
      if (!captchaVerifyParam) return;

      // RSA 加密密码
      const { data: publicKey } = await getPublicKeyApi();
      const encryptor = new JSEncrypt();
      encryptor.setPublicKey(publicKey);
      const encryptedPwd = encryptor.encrypt(password.value);
      if (!encryptedPwd) {
        showToast({ message: '密码加密失败，请重试', type: 'error' });
        return;
      }

      const res = await loginByPasswordApi({
        accountType: accountType.value,
        account: account.value.trim(),
        countryCode: loginType.value === 'phone' ? selectedCountryCode.value : undefined,
        password: encryptedPwd,
        encrypted: true,
        captchaVerifyParam,
        clientType: 'APP'
      });
      userStore.setLoginInfo(res.data);
    }

    showToast({ message: '登录成功', type: 'success' });
    const redirect = route.query.redirect as string;
    router.replace(redirect || '/');
  } catch (error) {
    console.error('login failed:', error);
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <div class="min-h-screen bg-white text-[#1c1c19] font-sans relative overflow-hidden">
    <div class="absolute inset-0 -z-10">
      <img src="https://images.unsplash.com/photo-1516734212186-a967f81ad0d7?auto=format&fit=crop&q=80&w=1000&blur=100"
        alt="Background" referrerpolicy="no-referrer" class="w-full h-full object-cover opacity-15" />
      <div class="absolute inset-0 bg-gradient-to-b from-transparent via-white/80 to-white"></div>
    </div>

    <button @click="goBack"
      class="absolute left-6 w-10 h-10 rounded-full bg-white/50 backdrop-blur-md flex items-center justify-center text-stone-600 active:scale-90 transition-all z-50"
      style="top: max(1.5rem, env(safe-area-inset-top));" type="button">
      <ArrowLeft class="w-5 h-5" />
    </button>

    <main class="max-w-md mx-auto flex flex-col min-h-screen px-8 relative z-10">
      <section class="pt-[8vh] pb-[4vh] flex flex-col items-center relative">
        <div class="absolute -top-12 -right-12 w-48 h-48 bg-[#94492c]/5 rounded-full blur-3xl"></div>
        <div class="relative z-10 flex flex-col items-center">
          <img 
            src="@/assets/logo.png" 
            alt="Logo"
            class="mb-4 rounded-full shadow-sm transition-all"
            :style="{ width: 'clamp(56px, 12vh, 80px)', height: 'clamp(56px, 12vh, 80px)', objectFit: 'cover' }"
          />
          <h1 class="text-xl font-bold tracking-tight text-[#1c1c19] sm:text-2xl">益宠家园</h1>
          <p class="text-[#54433d]/60 text-xs mt-1 font-medium tracking-widest opacity-80">为生命寻找希望</p>
        </div>
      </section>

      <section class="flex-1 flex flex-col justify-start relative z-10">
        <div class="space-y-[2vh]">
          <div class="group relative">
            <div
              class="flex items-center bg-[#f8f9fa] rounded-full py-1.5 pl-2 pr-3 border border-transparent transition-all duration-200 focus-within:border-[#94492c] focus-within:bg-white focus-within:ring-4 focus-within:ring-[#94492c]/5">
              <div
                class="flex-shrink-0 w-10 h-10 rounded-full bg-[#94492c]/10 flex items-center justify-center text-[#94492c] transition-all overflow-hidden">
                <span v-if="loginType === 'phone'" :style="{ fontSize: codeFontSize }"
                  class="font-bold whitespace-nowrap px-1">
                  {{ selectedCountryCode }}
                </span>
                <Mail v-else class="w-5 h-5" />
              </div>
              <div class="flex-1 ml-3">
                <input v-model="account" type="text" :placeholder="accountPlaceholder"
                  class="w-full bg-transparent border-none p-0 text-[#1c1c19] placeholder:text-stone-400 focus:ring-0 outline-none text-[16px]" />
              </div>
              <CountryDropdown :login-type="loginType" :is-open="isDropdownOpen"
                @toggle="isDropdownOpen = !isDropdownOpen" @close="isDropdownOpen = false" @select-email="onSelectEmail"
                @select-country="onSelectCountry" />
            </div>
          </div>

          <div class="group">
            <div
              class="flex items-center bg-[#f8f9fa] rounded-full py-1.5 pl-2 pr-3 border border-transparent transition-all duration-200 focus-within:border-[#94492c] focus-within:bg-white focus-within:ring-4 focus-within:ring-[#94492c]/5">
              <div
                class="flex-shrink-0 w-10 h-10 rounded-full bg-[#94492c]/10 flex items-center justify-center text-[#94492c]">
                <ShieldCheck v-if="authMode === 'code'" class="w-5 h-5" />
                <Lock v-else class="w-5 h-5" />
              </div>
              <div class="flex-1 ml-3">
                <input v-if="authMode === 'code'" v-model="code" type="text" inputmode="numeric" maxlength="6"
                  placeholder="请输入验证码"
                  class="w-full bg-transparent border-none p-0 text-[#1c1c19] placeholder:text-stone-400 focus:ring-0 outline-none text-[16px]" />
                <input v-else v-model="password" :type="showPassword ? 'text' : 'password'" placeholder="请输入登录密码"
                  class="w-full bg-transparent border-none p-0 text-[#1c1c19] placeholder:text-stone-400 focus:ring-0 outline-none text-[16px]" />
              </div>
              <button v-if="authMode === 'code'" @click="onSendCode" :disabled="countdown > 0" type="button"
                class="flex-shrink-0 flex items-center justify-center text-[12px] font-bold text-[#94492c] ml-2 bg-[#94492c]/5 rounded-full hover:bg-[#94492c]/10 transition-colors h-10 w-[90px] disabled:opacity-50 active:scale-95">
                <span v-if="countdown > 0">{{ countdown }}s</span>
                <span v-else>{{ hasSentOnce ? '重新获取' : '获取验证码' }}</span>
              </button>
              <button v-else @click="showPassword = !showPassword" type="button"
                class="flex-shrink-0 flex items-center justify-center gap-2 text-[12px] font-bold text-[#94492c] ml-2 bg-[#94492c]/5 rounded-full hover:bg-[#94492c]/10 transition-colors h-10 w-[90px] active:scale-95">
                <span>{{ showPassword ? '隐藏' : '显示' }}</span>
                <EyeOff v-if="!showPassword" class="w-3.5 h-3.5" />
                <Eye v-else class="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>

        <div class="mt-[4vh] space-y-4">
          <button @click="handleLogin" :disabled="submitting" type="button"
            class="w-full h-14 bg-[#94492c] text-white font-bold text-base rounded-full shadow-lg shadow-[#94492c]/20 active:scale-[0.98] transition-all duration-200 disabled:opacity-60">
            {{ submitting ? '请稍候' : authMode === 'code' ? '登录 / 注册' : '登录' }}
          </button>

          <div class="flex items-center px-4" :class="authMode === 'code' ? 'justify-center' : 'justify-between'">
            <button v-if="authMode === 'password'" type="button" @click="openResetSheet"
              class="text-xs font-medium text-[#54433d]/70 hover:text-[#94492c] transition-colors p-2">
              忘记密码？
            </button>
            <button @click="toggleAuthMode" type="button"
              class="text-xs font-medium text-[#94492c] hover:opacity-80 transition-colors p-2">
              {{ authMode === 'code' ? '使用密码登录' : '使用验证码登录' }}
            </button>
          </div>
        </div>

      </section>

      <div class="pb-[safe-area-inset-bottom] mb-6">
        <AgreementFooter v-model="agreed" />
      </div>
    </main>

    <PasswordResetSheet
      :visible="resetSheetVisible"
      :initial-account-type="loginType"
      :initial-account="account"
      :initial-country-code="selectedCountryCode"
      @close="resetSheetVisible = false"
      @success="handleResetSuccess"
    />
  </div>
</template>

<style scoped>
* {
  -webkit-tap-highlight-color: transparent;
}

input {
  font-size: 16px !important;
}
</style>
