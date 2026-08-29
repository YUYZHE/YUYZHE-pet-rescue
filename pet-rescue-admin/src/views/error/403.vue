<script setup lang="ts">
import { useRouter } from 'vue-router';

const router = useRouter();
</script>

<template>
  <div class="forbidden-page">
    <div class="forbidden-card">
      <h1>403</h1>
      <p>当前账号没有机构后台访问权限。</p>
      <el-button type="primary" @click="router.replace({ name: 'login' })">重新登录</el-button>
    </div>
  </div>
</template>

<style scoped>
.forbidden-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: #f5f7fb;
}

.forbidden-card {
  width: 360px;
  padding: 36px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  background: #fff;
  text-align: center;
}

.forbidden-card h1 {
  margin: 0;
  color: #14213d;
  font-size: 54px;
}

.forbidden-card p {
  margin: 8px 0 24px;
  color: #6b7280;
}
</style>
