<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue';
import { ChevronDown, Eye, EyeOff, Loader2, LockKeyhole, X } from 'lucide-vue-next';
import JSEncrypt from 'jsencrypt';
import { getPublicKeyApi, resetPasswordApi, sendCodeApi } from '@/api/auth';
import { showAliyunCaptcha } from '@/composables/useAliyunCaptcha';
import { useToast } from '@/composables/useToast';
import { countries } from '@/constants/countries';
import type { LoginAccountType } from '@/types/user';

interface ResetAccountOption {
  type: LoginAccountType;
  account: string;
  countryCode?: string;
  label: string;
}

const props = withDefaults(defineProps<{
  visible: boolean;
  initialAccountType?: LoginAccountType;
  initialAccount?: string | null;
  initialCountryCode?: string;
  accountOptions?: ResetAccountOption[];
}>(), {
  initialAccountType: 'phone',
  initialAccount: '',
  initialCountryCode: '+86',
  accountOptions: () => []
});

const emit = defineEmits<{
  (e: 'close'): void;
  (e: 'success', payload: { accountType: LoginAccountType; account: string; countryCode?: string }): void;
}>();

const { showToast } = useToast();

const accountType = ref<LoginAccountType>('phone');
const account = ref('');
const countryCode = ref('+86');
const code = ref('');
const newPassword = ref('');
const confirmPassword = ref('');
const showPassword = ref(false);
const showConfirmPassword = ref(false);
const countryPickerOpen = ref(false);
const sendingCode = ref(false);
const submitting = ref(false);
const countdown = ref(0);
const sentOnce = ref(false);
let timer: number | null = null;

const lockedToOptions = computed(() => props.accountOptions.length > 0);
const selectedCountryName = computed(() => countries.find(item => item.code === countryCode.value)?.name || '国家/地区');
const accountPlaceholder = computed(() => accountType.value === 'phone' ? `${selectedCountryName.value}手机号` : '请输入邮箱');

const currentPayload = computed(() => ({
  accountType: accountType.value,
  account: account.value.trim(),
  countryCode: accountType.value === 'phone' ? countryCode.value : undefined
}));

watch(() => props.visible, (visible) => {
  if (visible) {
    resetForm();
  } else {
    countryPickerOpen.value = false;
  }
});

const resetForm = () => {
  const firstOption = props.accountOptions[0];
  accountType.value = firstOption?.type || props.initialAccountType;
  countryCode.value = firstOption?.countryCode || props.initialCountryCode || '+86';
  account.value = firstOption?.account || props.initialAccount || '';
  code.value = '';
  newPassword.value = '';
  confirmPassword.value = '';
  showPassword.value = false;
  showConfirmPassword.value = false;
  countryPickerOpen.value = false;
};

const close = () => {
  if (sendingCode.value || submitting.value) return;
  emit('close');
};

const selectOption = (option: ResetAccountOption) => {
  accountType.value = option.type;
  account.value = option.account;
  countryCode.value = option.countryCode || '+86';
  code.value = '';
};

const selectCountry = (value: string) => {
  countryCode.value = value;
  countryPickerOpen.value = false;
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

const sendResetCode = async () => {
  if (countdown.value > 0 || sendingCode.value || !validateAccount()) return;

  const captchaVerifyParam = await withCaptcha();
  if (!captchaVerifyParam) return;

  sendingCode.value = true;
  try {
    const res = await sendCodeApi({
      ...currentPayload.value,
      scene: 'reset_password',
      captchaVerifyParam
    });
    if (res.data?.debugCode) {
      console.info('dev reset password code:', res.data.debugCode);
    }
    showToast({ message: '验证码已发送', type: 'success' });
    startCountdown(res.data?.resendAfter || 60);
  } catch (error) {
    console.error('发送重置密码验证码失败', error);
  } finally {
    sendingCode.value = false;
  }
};

const submitReset = async () => {
  if (submitting.value || !validateResetForm()) return;

  const captchaVerifyParam = await withCaptcha();
  if (!captchaVerifyParam) return;

  submitting.value = true;
  try {
    // RSA 加密新密码
    const { data: publicKey } = await getPublicKeyApi();
    const encryptor = new JSEncrypt();
    encryptor.setPublicKey(publicKey);
    const encryptedPwd = encryptor.encrypt(newPassword.value);
    if (!encryptedPwd) {
      showToast({ message: '密码加密失败，请重试', type: 'error' });
      return;
    }

    await resetPasswordApi({
      ...currentPayload.value,
      code: code.value.trim(),
      newPassword: encryptedPwd,
      encrypted: true,
      captchaVerifyParam
    });
    showToast({ message: '密码已重置，请使用新密码登录', type: 'success' });
    emit('success', currentPayload.value);
    emit('close');
  } catch (error) {
    console.error('重置密码失败', error);
  } finally {
    submitting.value = false;
  }
};

const validateResetForm = () => {
  if (!validateAccount()) return false;
  if (!code.value.trim()) {
    showToast({ message: '请输入验证码', type: 'warning' });
    return false;
  }
  if (newPassword.value.length < 6 || newPassword.value.length > 72) {
    showToast({ message: '新密码长度需为 6-72 位', type: 'warning' });
    return false;
  }
  if (newPassword.value !== confirmPassword.value) {
    showToast({ message: '两次输入的新密码不一致', type: 'warning' });
    return false;
  }
  return true;
};

const validateAccount = () => {
  const value = account.value.trim();
  if (!value) {
    showToast({ message: accountType.value === 'phone' ? '请输入手机号' : '请输入邮箱', type: 'warning' });
    return false;
  }
  if (accountType.value === 'phone' && !/^\+?\d[\d\s-]{5,18}$/.test(value)) {
    showToast({ message: '手机号格式不正确', type: 'warning' });
    return false;
  }
  if (accountType.value === 'email' && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(value)) {
    showToast({ message: '邮箱格式不正确', type: 'warning' });
    return false;
  }
  return true;
};

const startCountdown = (seconds: number) => {
  countdown.value = seconds;
  sentOnce.value = true;
  if (timer) return;
  timer = window.setInterval(() => {
    countdown.value -= 1;
    if (countdown.value <= 0 && timer) {
      clearInterval(timer);
      timer = null;
      countdown.value = 0;
    }
  }, 1000);
};

onUnmounted(() => {
  if (timer) {
    clearInterval(timer);
    timer = null;
  }
});
</script>

<template>
  <Teleport to="body">
    <transition name="fade">
      <div v-if="visible" class="fixed inset-0 z-[120] bg-black/40 backdrop-blur-[2px]" @click="close"></div>
    </transition>

    <transition name="sheet">
      <section v-if="visible" class="reset-sheet">
        <div class="sheet-handle"></div>
        <div class="mb-4 flex items-center justify-between">
          <div class="flex items-center gap-3">
            <span class="flex h-10 w-10 items-center justify-center rounded-2xl bg-[#94492c]/10 text-[#94492c]">
              <LockKeyhole class="h-5 w-5" />
            </span>
            <div>
              <h2 class="text-[18px] font-bold">重置登录密码</h2>
              <p class="mt-1 text-[12px] text-stone-400">通过已验证手机号或邮箱确认身份</p>
            </div>
          </div>
          <button type="button" class="close-button" @click="close">
            <X class="h-5 w-5" />
          </button>
        </div>

        <div class="space-y-3">
          <div v-if="lockedToOptions" class="rounded-2xl bg-white p-3">
            <p class="mb-2 text-[12px] font-bold text-stone-500">验证方式</p>
            <div class="grid gap-2" :class="accountOptions.length > 1 ? 'grid-cols-2' : 'grid-cols-1'">
              <button
                v-for="option in accountOptions"
                :key="`${option.type}:${option.account}`"
                type="button"
                class="rounded-xl border px-3 py-2 text-left text-[12px] font-bold transition"
                :class="accountType === option.type && account === option.account ? 'border-[#94492c] bg-[#94492c]/5 text-[#94492c]' : 'border-stone-100 bg-stone-50 text-stone-500'"
                @click="selectOption(option)"
              >
                {{ option.label }}
              </button>
            </div>
          </div>

          <template v-else>
            <div class="mode-tabs">
              <button type="button" :class="{ active: accountType === 'phone' }" @click="accountType = 'phone'">手机号</button>
              <button type="button" :class="{ active: accountType === 'email' }" @click="accountType = 'email'">邮箱</button>
            </div>
            <div v-if="accountType === 'phone'" class="phone-field">
              <div class="relative">
                <button type="button" class="country-select" @click.stop="countryPickerOpen = !countryPickerOpen">
                  <span class="country-code">{{ countryCode }}</span>
                  <ChevronDown class="h-3.5 w-3.5 transition-transform" :class="{ 'rotate-180': countryPickerOpen }" />
                </button>
                <transition name="fade">
                  <div v-if="countryPickerOpen" class="country-menu">
                    <button
                      v-for="country in countries"
                      :key="country.iso2"
                      type="button"
                      class="country-option"
                      @click="selectCountry(country.code)"
                    >
                      <span class="truncate">{{ country.name }}</span>
                      <span class="text-stone-400">{{ country.code }}</span>
                    </button>
                  </div>
                </transition>
              </div>
              <input v-model="account" class="form-input" :placeholder="accountPlaceholder" inputmode="tel" autocomplete="tel" @focus="countryPickerOpen = false" />
            </div>
            <input v-else v-model="account" class="form-input h-12" placeholder="请输入邮箱" inputmode="email" autocomplete="email" />
          </template>

          <div class="action-field">
            <input v-model="code" class="form-input" placeholder="请输入验证码" inputmode="numeric" maxlength="6" />
            <button type="button" class="code-button" :disabled="countdown > 0 || sendingCode" @click="sendResetCode">
              <Loader2 v-if="sendingCode" class="h-4 w-4 animate-spin" />
              <span v-else-if="countdown > 0">{{ countdown }}s</span>
              <span v-else>{{ sentOnce ? '重新获取' : '获取验证码' }}</span>
            </button>
          </div>

          <div class="form-row">
            <input v-model="newPassword" :type="showPassword ? 'text' : 'password'" class="form-input" placeholder="新密码，至少 6 位" autocomplete="new-password" />
            <button type="button" class="icon-toggle" @click="showPassword = !showPassword">
              <Eye v-if="showPassword" class="h-4 w-4" />
              <EyeOff v-else class="h-4 w-4" />
            </button>
          </div>
          <div class="form-row">
            <input v-model="confirmPassword" :type="showConfirmPassword ? 'text' : 'password'" class="form-input" placeholder="再次输入新密码" autocomplete="new-password" />
            <button type="button" class="icon-toggle" @click="showConfirmPassword = !showConfirmPassword">
              <Eye v-if="showConfirmPassword" class="h-4 w-4" />
              <EyeOff v-else class="h-4 w-4" />
            </button>
          </div>
        </div>

        <button type="button" class="primary-button mt-5 w-full" :disabled="submitting" @click="submitReset">
          <Loader2 v-if="submitting" class="h-4 w-4 animate-spin" />
          确认重置
        </button>
      </section>
    </transition>
  </Teleport>
</template>

<style scoped>
* {
  -webkit-tap-highlight-color: transparent;
}

input {
  font-size: 16px;
}

.reset-sheet {
  position: fixed;
  inset-inline: 0;
  bottom: 0;
  z-index: 121;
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

.close-button,
.icon-toggle {
  display: flex;
  height: 2.75rem;
  width: 2.75rem;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 1rem;
  background: #ffffff;
  color: #78716c;
}

.mode-tabs {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.5rem;
  border-radius: 1rem;
  background: #ffffff;
  padding: 0.35rem;
}

.mode-tabs button {
  height: 2.4rem;
  border: 0;
  border-radius: 0.8rem;
  background: transparent;
  color: #78716c;
  font-size: 0.86rem;
  font-weight: 800;
}

.mode-tabs button.active {
  background: #94492c;
  color: #ffffff;
}

.form-row,
.phone-field,
.action-field {
  display: grid;
  align-items: center;
  gap: 0.5rem;
}

.form-row {
  grid-template-columns: minmax(0, 1fr) 2.75rem;
}

.phone-field {
  grid-template-columns: minmax(5.75rem, 0.42fr) minmax(0, 1fr);
}

.action-field {
  grid-template-columns: minmax(0, 1fr) 6.5rem;
}

.form-input,
.country-select {
  width: 100%;
  min-width: 0;
  height: 3rem;
  border: 0;
  border-radius: 1rem;
  background: #ffffff;
  color: #1c1c19;
  outline: none;
  padding: 0 0.9rem;
}

.form-input::placeholder {
  color: #a8a29e;
}

.country-select {
  display: flex;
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
  z-index: 130;
  width: min(16rem, calc(100vw - 2.5rem));
  max-height: 16rem;
  overflow-y: auto;
  border: 1px solid #f5f5f4;
  border-radius: 1rem;
  background: #ffffff;
  padding: 0.4rem;
  box-shadow: 0 18px 45px rgba(28, 28, 25, 0.16);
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
.primary-button {
  display: flex;
  height: 3rem;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  border: 0;
  border-radius: 1rem;
  background: #94492c;
  color: #ffffff;
  font-size: 0.86rem;
  font-weight: 800;
}

.code-button {
  width: 100%;
  font-size: 0.78rem;
}

.code-button:disabled,
.primary-button:disabled {
  opacity: 0.6;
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
