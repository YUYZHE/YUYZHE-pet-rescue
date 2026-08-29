<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import {
  ArrowRight,
  BadgeCheck,
  BellRing,
  Building2,
  ClipboardCheck,
  FilePenLine,
  KeyRound,
  Landmark,
  LockKeyhole,
  Mail,
  MapPinned,
  Phone,
  ShieldCheck
} from 'lucide-vue-next';
import JSEncrypt from 'jsencrypt';
import { getPublicKeyApi, loginByOrgPasswordApi } from '@/api/auth';
import { showAliyunCaptcha } from '@/composables/useAliyunCaptcha';
import { countries } from '@/constants/countries';
import { useAuthStore } from '@/stores/auth';
import type { PasswordLoginPayload } from '@/types/auth';

type LoginAccountType = PasswordLoginPayload['accountType'];

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();
const formRef = ref<FormInstance>();
const submitting = ref(false);

const form = reactive({
  accountType: 'phone' as LoginAccountType,
  account: '',
  password: ''
});
const selectedCountryCode = ref('+86');
const countrySearchKeyword = ref('');

const workbenchCards = [
  {
    title: '领养待办',
    description: '进入后优先处理待审核申请、面谈安排、试养反馈与确认流转。',
    signal: '申请审核 / 面谈 / 试养',
    icon: ClipboardCheck
  },
  {
    title: '动物档案',
    description: '维护本机构动物资料、健康记录、图片视频与上下架状态。',
    signal: '资料维护 / 健康记录',
    icon: FilePenLine
  },
  {
    title: '运营协同',
    description: '发布机构活动，管理捐赠项目，并向相关用户发送业务提醒。',
    signal: '活动 / 捐赠 / 通知',
    icon: BellRing
  }
];

const boundaryItems = [
  '平台开通账号',
  '只看本机构数据',
  '关键操作留痕'
];

const validateAccount = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const account = value.trim();
  if (!account) {
    callback(new Error(form.accountType === 'phone' ? '请输入手机号' : '请输入邮箱'));
    return;
  }
  if (form.accountType === 'email') {
    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    callback(emailPattern.test(account) ? undefined : new Error('邮箱格式不正确'));
    return;
  }
  const phonePattern = /^\+?\d[\d\s-]{5,18}$/;
  callback(phonePattern.test(account) ? undefined : new Error('手机号格式不正确'));
};

const rules: FormRules = {
  account: [{ validator: validateAccount, trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ]
};

const redirect = computed(() => String(route.query.redirect || '/select-org'));
const accountPlaceholder = computed(() => (form.accountType === 'phone' ? '请输入管理员手机号' : '请输入管理员邮箱'));
const accountPrefixIcon = computed(() => (form.accountType === 'phone' ? Phone : Mail));
const selectedCountry = computed(() => countries.find((country) => country.code === selectedCountryCode.value));
const filteredCountries = computed(() => {
  const keyword = countrySearchKeyword.value;
  if (!keyword) return countries;
  return countries.filter((country) => (
    country.name.toLowerCase().includes(keyword)
    || country.code.includes(keyword)
    || country.iso2.toLowerCase().includes(keyword)
  ));
});
const accountHelper = computed(() => (
  form.accountType === 'phone'
    ? `当前区号：${selectedCountry.value?.name || '已选地区'} ${selectedCountryCode.value}；也可直接输入 + 开头的完整国际手机号`
    : '邮箱会以小写形式由后端标准化'
));

const switchAccountType = (type: LoginAccountType) => {
  form.accountType = type;
  form.account = '';
  formRef.value?.clearValidate('account');
};

const filterCountries = (keyword: string) => {
  countrySearchKeyword.value = keyword.trim().toLowerCase();
};

const handleCountryDropdownVisible = (visible: boolean) => {
  if (!visible) countrySearchKeyword.value = '';
};

const withCaptcha = async (): Promise<string | null> => {
  if (import.meta.env.DEV && import.meta.env.VITE_USE_REAL_CAPTCHA !== 'true') {
    return 'dev-captcha';
  }

  const sceneId = import.meta.env.VITE_ALIYUN_CAPTCHA_SCENE_ID;
  const prefix = import.meta.env.VITE_ALIYUN_CAPTCHA_PREFIX;

  if (!sceneId || !prefix) {
    ElMessage.warning('缺少阿里云验证码配置，请联系系统管理员');
    return null;
  }

  const res = await showAliyunCaptcha(sceneId, prefix);
  if (!res.ok || !res.captchaVerifyParam) {
    ElMessage.warning(res.errorMessage || '请先完成安全验证');
    return null;
  }

  return res.captchaVerifyParam;
};

let cachedPublicKey: string | null = null;

const encryptPassword = async (raw: string): Promise<string> => {
  if (!cachedPublicKey) {
    const res = await getPublicKeyApi();
    cachedPublicKey = res.data;
  }
  const encryptor = new JSEncrypt();
  encryptor.setPublicKey(cachedPublicKey);
  const encrypted = encryptor.encrypt(raw);
  if (!encrypted) throw new Error('密码加密失败');
  return encrypted;
};

const buildLoginPayload = (captchaVerifyParam: string, encryptedPwd: string): PasswordLoginPayload => ({
  accountType: form.accountType,
  account: form.account.trim(),
  countryCode: form.accountType === 'phone' ? selectedCountryCode.value : undefined,
  password: encryptedPwd,
  encrypted: true,
  captchaVerifyParam,
  clientType: 'WEB_ADMIN'
});

const handleLogin = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  try {
    submitting.value = true;
    const captchaVerifyParam = await withCaptcha();
    if (!captchaVerifyParam) return;

    const encryptedPwd = await encryptPassword(form.password);
    const res = await loginByOrgPasswordApi(buildLoginPayload(captchaVerifyParam, encryptedPwd));
    if (!res.data.roles.includes('org_admin')) {
      ElMessage.warning('当前账号未绑定机构管理员角色，不能进入机构后台');
      return;
    }
    if (!res.data.organizations?.length) {
      ElMessage.warning('当前账号未绑定可管理机构，请联系平台管理员');
      return;
    }
    authStore.setLoginInfo(res.data);
    ElMessage.success('登录成功');
    await router.replace(redirect.value);
  } finally {
    submitting.value = false;
  }
};

const openOrganizationApplication = () => {
  const appUrl = import.meta.env.VITE_APP_ORG_APPLICATION_URL || 'http://localhost:5173/my/organization-application';
  window.open(appUrl, '_blank', 'noopener,noreferrer');
};
</script>

<template>
  <main class="login-page">
    <section class="gateway-panel" aria-label="机构后台入口说明">
      <div class="brand-row">
        <img class="brand-logo" src="/favicon-96x96.png" alt="益宠机构端" />
        <div>
          <h1>益宠机构端</h1>
          <p>机构救助工作台</p>
        </div>
      </div>

      <div class="gateway-copy">
        <h2>
          <span>机构工作台入口</span>
          <span>处理今日待办</span>
        </h2>
        <p>
          用于救助机构工作人员登录。账号由平台开通并绑定机构，进入后聚焦待办审核、动物档案、活动捐赠与通知协同。
        </p>
      </div>

      <div class="capability-grid" aria-label="登录后工作台内容">
        <article v-for="item in workbenchCards" :key="item.title" class="capability-card">
          <div class="capability-icon">
            <component :is="item.icon" :size="18" />
          </div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.description }}</p>
          <span>{{ item.signal }}</span>
        </article>
      </div>

      <div class="boundary-bar" aria-label="入口边界">
        <div v-for="item in boundaryItems" :key="item">
          <BadgeCheck :size="16" />
          <span>{{ item }}</span>
        </div>
      </div>
    </section>

    <section class="login-panel" aria-label="机构管理员登录">
      <div class="login-card">
        <div class="login-card__header">
          <div class="header-mark">
            <Landmark :size="22" />
          </div>
          <div>
            <p>机构入口</p>
            <h2>机构管理员登录</h2>
          </div>
        </div>

        <div class="security-strip">
          <ShieldCheck :size="18" />
          <span>无账号请联系平台管理员开通；后台不提供自助注册。</span>
        </div>

        <button class="application-link" type="button" @click="openOrganizationApplication">
          <Building2 :size="17" />
          <span>还没有机构账号？申请机构入驻</span>
          <ArrowRight :size="16" />
        </button>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="login-form"
          @keyup.enter="handleLogin"
        >
          <div class="account-switch" aria-label="登录账号类型">
            <button
              type="button"
              :class="{ active: form.accountType === 'phone' }"
              @click="switchAccountType('phone')"
            >
              <Phone :size="15" />
              手机号
            </button>
            <button
              type="button"
              :class="{ active: form.accountType === 'email' }"
              @click="switchAccountType('email')"
            >
              <Mail :size="15" />
              邮箱
            </button>
          </div>

          <el-form-item label="管理员账号" prop="account">
            <div v-if="form.accountType === 'phone'" class="phone-account-row">
              <el-select
                v-model="selectedCountryCode"
                class="country-code-select"
                filterable
                :filter-method="filterCountries"
                :fit-input-width="false"
                :teleported="true"
                aria-label="选择手机号区号"
                @visible-change="handleCountryDropdownVisible"
              >
                <el-option
                  v-for="country in filteredCountries"
                  :key="`${country.iso2}-${country.code}`"
                  :label="country.code"
                  :value="country.code"
                >
                  <div class="country-option">
                    <span>{{ country.name }}</span>
                    <strong>{{ country.code }}</strong>
                  </div>
                </el-option>
              </el-select>
              <el-input class="phone-account-input" v-model="form.account" size="large" :placeholder="accountPlaceholder" clearable>
                <template #prefix>
                  <Phone :size="17" />
                </template>
              </el-input>
            </div>
            <el-input v-else v-model="form.account" size="large" :placeholder="accountPlaceholder" clearable>
              <template #prefix>
                <component :is="accountPrefixIcon" :size="17" />
              </template>
            </el-input>
            <p class="field-help">{{ accountHelper }}</p>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入登录密码">
              <template #prefix>
                <LockKeyhole :size="17" />
              </template>
            </el-input>
          </el-form-item>

          <div class="login-meta">
            <span><KeyRound :size="14" /> 密码登录</span>
            <span><ShieldCheck :size="14" /> 安全验证</span>
            <span><MapPinned :size="14" /> 机构数据隔离</span>
          </div>

          <el-button type="primary" size="large" class="login-button" :loading="submitting" @click="handleLogin">
            <span>进入机构工作台</span>
            <ArrowRight :size="18" />
          </el-button>
        </el-form>

        <div class="login-footer">
          <ShieldCheck :size="17" />
          <span>通过安全验证后进入当前机构工作台；非机构管理员账号将被拦截。</span>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  --page-bg: #f5f7fb;
  --ink: #101828;
  --muted: #667085;
  --line: #d7dee8;
  --brand: #16213d;
  --accent: #f4a261;
  --teal: #1f6f73;
  min-height: 100vh;
  min-width: 1200px;
  display: grid;
  grid-template-columns: minmax(680px, 1.04fr) minmax(500px, 0.96fr);
  background: var(--page-bg);
  overflow: hidden;
}

.gateway-panel {
  position: relative;
  min-height: 100vh;
  padding: 42px 56px 44px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
  color: #f8fafc;
  background:
    linear-gradient(135deg, rgb(17 31 56 / 96%), rgb(30 83 87 / 92%)),
    url("@/assets/hero.png") center / cover;
  isolation: isolate;
}

.gateway-panel::before {
  position: absolute;
  inset: 0;
  z-index: -1;
  content: "";
  background:
    linear-gradient(90deg, rgb(255 255 255 / 5%) 1px, transparent 1px),
    linear-gradient(0deg, rgb(255 255 255 / 5%) 1px, transparent 1px);
  background-size: 48px 48px;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  box-shadow: 0 18px 42px rgb(0 0 0 / 18%);
}

.brand-row h1,
.brand-row p,
.gateway-copy h2,
.gateway-copy p,
.capability-card h3,
.capability-card p,
.login-card__header h2,
.login-card__header p,
.field-help {
  margin: 0;
}

.brand-row h1 {
  font-size: 22px;
  font-weight: 800;
  line-height: 30px;
}

.brand-row p {
  color: rgb(248 250 252 / 64%);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0;
}

.gateway-copy {
  max-width: 720px;
  margin-top: 70px;
}

.gateway-copy h2 {
  max-width: 690px;
  color: #fff;
  font-size: 46px;
  font-weight: 850;
  line-height: 1.14;
  letter-spacing: 0;
}

.gateway-copy h2 span {
  display: block;
}

.gateway-copy > p:last-child {
  margin-top: 20px;
  max-width: 620px;
  color: rgb(248 250 252 / 76%);
  font-size: 16px;
  line-height: 1.8;
}

.capability-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-top: 48px;
}

.capability-card {
  min-height: 188px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  border: 1px solid rgb(255 255 255 / 14%);
  border-radius: 8px;
  background: rgb(255 255 255 / 8%);
  box-shadow: 0 20px 48px rgb(0 0 0 / 14%);
  backdrop-filter: blur(18px);
}

.capability-icon {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: rgb(244 162 97 / 16%);
  color: var(--accent);
}

.capability-card h3 {
  margin-top: 16px;
  color: #fff;
  font-size: 16px;
  font-weight: 800;
}

.capability-card p {
  margin-top: 10px;
  flex: 1;
  color: rgb(248 250 252 / 70%);
  font-size: 13px;
  line-height: 1.7;
}

.capability-card span {
  margin-top: 16px;
  width: fit-content;
  padding: 5px 8px;
  border-radius: 6px;
  background: rgb(20 33 61 / 52%);
  color: rgb(248 250 252 / 70%);
  font-size: 11px;
  font-weight: 700;
}

.boundary-bar {
  margin-top: 34px;
  padding-top: 18px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  border-top: 1px solid rgb(255 255 255 / 14%);
}

.boundary-bar div {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  color: rgb(248 250 252 / 78%);
  font-size: 13px;
  font-weight: 700;
}

.boundary-bar svg {
  flex: 0 0 auto;
  color: var(--accent);
}

.login-panel {
  min-height: 100vh;
  padding: 44px;
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at 50% 46%, rgb(22 33 61 / 8%), transparent 36%),
    linear-gradient(135deg, #f8fafc 0%, #eef2f7 100%);
}

.login-card {
  width: 460px;
  padding: 36px;
  border: 1px solid rgb(203 213 225 / 88%);
  border-radius: 8px;
  background: rgb(255 255 255 / 94%);
  box-shadow: 0 32px 90px rgb(15 23 42 / 14%);
}

.login-card__header {
  display: flex;
  align-items: center;
  gap: 14px;
}

.header-mark {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: var(--brand);
  color: var(--accent);
}

.login-card__header p {
  color: #8a94a6;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
}

.login-card__header h2 {
  margin-top: 4px;
  color: var(--ink);
  font-size: 26px;
  font-weight: 850;
  line-height: 34px;
}

.security-strip {
  margin: 26px 0 26px;
  padding: 12px 14px;
  display: flex;
  align-items: center;
  gap: 9px;
  border-radius: 8px;
  background: #ecfdf3;
  color: #166534;
  font-size: 13px;
  font-weight: 700;
  line-height: 20px;
}

.application-link {
  width: 100%;
  min-height: 44px;
  margin: -12px 0 22px;
  padding: 0 13px;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
  background: #fff;
  color: var(--brand);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.application-link:hover {
  border-color: var(--brand);
  box-shadow: 0 10px 24px rgb(20 33 61 / 8%);
}

.application-link:active {
  transform: translateY(1px);
}

.login-form {
  width: 100%;
}

.account-switch {
  margin-bottom: 22px;
  padding: 4px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px;
  border: 1px solid #dbe3ef;
  border-radius: 8px;
  background: #f8fafc;
}

.account-switch button {
  height: 38px;
  border: 0;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  color: #64748b;
  background: transparent;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;
}

.account-switch button.active {
  color: var(--brand);
  background: #fff;
  box-shadow: 0 8px 22px rgb(15 23 42 / 8%);
}

.account-switch button:focus-visible,
.login-button:focus-visible {
  outline: 3px solid rgb(244 162 97 / 36%);
  outline-offset: 2px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.login-form :deep(.el-form-item__label) {
  margin-bottom: 8px;
  color: #344054;
  font-size: 13px;
  font-weight: 800;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 48px;
  border-radius: 8px;
  box-shadow: 0 0 0 1px #dbe3ef inset;
}

.login-form :deep(.el-input__wrapper:hover),
.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--brand) inset, 0 12px 28px rgb(20 33 61 / 8%);
}

.login-form :deep(.el-input__prefix) {
  color: #64748b;
}

.phone-account-row {
  display: grid;
  grid-template-columns: 90px minmax(0, 1fr);
  gap: 8px;
  width: 100%;
}

.country-code-select {
  width: 100%;
}

.country-code-select :deep(.el-select__wrapper) {
  min-height: 48px;
  border-radius: 8px;
  background: #f8fafc;
  box-shadow: 0 0 0 1px #dbe3ef inset;
}

.country-code-select :deep(.el-select__wrapper:hover),
.country-code-select :deep(.el-select__wrapper.is-focused) {
  box-shadow: 0 0 0 1px var(--brand) inset;
}

.country-code-select :deep(.el-select__selected-item) {
  color: var(--brand);
  font-size: 13px;
  font-weight: 800;
}

.country-option {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.country-option strong {
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

.field-help {
  margin-top: 7px;
  color: #8a94a6;
  font-size: 12px;
  line-height: 18px;
}

.login-meta {
  margin: 2px 0 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.login-meta span {
  padding: 6px 9px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border-radius: 6px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
}

.login-button {
  width: 100%;
  min-height: 48px;
  border: 0;
  border-radius: 8px;
  background: var(--brand);
  font-size: 15px;
  font-weight: 850;
}

.login-button:hover,
.login-button:focus {
  background: #1e345f;
}

.login-button :deep(span) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.login-footer {
  margin-top: 22px;
  padding-top: 18px;
  display: flex;
  align-items: center;
  gap: 9px;
  border-top: 1px solid #e5e9f2;
  color: #64748b;
  font-size: 13px;
  line-height: 20px;
}

@media (max-height: 760px) and (min-width: 1200px) {
  .gateway-panel {
    padding-top: 34px;
    padding-bottom: 32px;
  }

  .gateway-copy {
    margin-top: 44px;
  }

  .gateway-copy h2 {
    font-size: 40px;
  }

  .capability-card {
    min-height: 168px;
  }

  .boundary-bar {
    margin-top: 24px;
  }

  .login-card {
    padding: 32px;
  }
}
</style>
