<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { loginByPassword, loadMe } from '@/api/auth';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);

const form = reactive({
  accountType: 'phone' as 'phone' | 'email',
  account: '',
  password: ''
});

function ensurePlatformRole() {
  if (!authStore.roles.includes('platform_admin')) {
    authStore.logout();
    throw new Error('当前账号没有平台管理权限');
  }
}

async function submit() {
  loading.value = true;
  try {
    const response = await loginByPassword({
      accountType: form.accountType,
      account: form.account,
      countryCode: '+86',
      password: form.password,
      encrypted: false,
      clientType: 'PLATFORM_ADMIN',
      deviceId: 'platform-web',
      deviceName: '平台管理端'
    });
    authStore.setLoginResult(response.data);
    const me = await loadMe();
    authStore.setLoginResult(me.data);
    ensurePlatformRole();
    await router.replace((route.query.redirect as string) || '/dashboard');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '登录失败');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-card">
      <h1>平台管理端</h1>
      <p>登录后可管理用户账号与救助机构基础信息。</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="账号类型">
          <el-radio-group v-model="form.accountType">
            <el-radio-button value="phone">手机号</el-radio-button>
            <el-radio-button value="email">邮箱</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账号">
          <el-input v-model.trim="form.account" placeholder="请输入手机号或邮箱" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" @keyup.enter="submit" />
        </el-form-item>
        <div class="form-footer">
          <el-button type="primary" :loading="loading" @click="submit">登录</el-button>
        </div>
      </el-form>
    </section>
  </main>
</template>
