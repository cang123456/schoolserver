<template>
  <div class="not-found">
    <div class="code">404</div>
    <div class="title">页面走丢了</div>
    <div class="desc">你访问的页面不存在或已被移除，请检查地址是否正确。</div>
    <div class="actions">
      <el-button type="primary" @click="router.replace('/dashboard')">返回工作台</el-button>
      <el-button @click="router.back()">返回上一页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped lang="scss">
.not-found {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: var(--page-bg);
  padding: 40px;
}

.code {
  font-size: 96px;
  font-weight: 800;
  line-height: 1;
  color: var(--brand);
  letter-spacing: 4px;
  opacity: 0.9;
}

.title {
  font-size: 20px;
  font-weight: 600;
  margin: 18px 0 10px;
  color: var(--text-1);
}

.desc {
  font-size: 13px;
  color: var(--text-3);
  margin-bottom: 26px;
}

.actions {
  display: flex;
  gap: 12px;
}
</style>