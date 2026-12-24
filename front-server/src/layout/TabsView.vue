<template>
  <div class="tabs-view">
    <div class="tabs-inner">
      <div
        v-for="tab in tabs"
        :key="tab.path"
        class="tab"
        :class="{ active: tab.path === active }"
        @click="go(tab)"
      >
        <span class="tab-title">{{ tab.title }}</span>
        <el-icon v-if="tab.path !== HOME" class="close" @click.stop="close(tab)">
          <Close />
        </el-icon>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Close } from '@element-plus/icons-vue'

const HOME = '/dashboard'
const route = useRoute()
const router = useRouter()
const tabs = ref([])
const active = ref('')

/** 访问过的页面自动加入标签页 */
watch(
  () => route.path,
  () => {
    if (route.meta.public || route.path === '/' || route.path === '/login') return
    active.value = route.path
    if (!tabs.value.some((tab) => tab.path === route.path)) {
      tabs.value.push({ path: route.path, title: route.meta.title || route.path })
    }
  },
  { immediate: true }
)

const go = (tab) => {
  if (tab.path !== route.path) router.push(tab.path)
}

const close = (tab) => {
  const index = tabs.value.findIndex((item) => item.path === tab.path)
  if (index === -1) return
  tabs.value.splice(index, 1)
  if (tab.path === route.path) {
    const next = tabs.value[index] || tabs.value[index - 1]
    router.push(next ? next.path : HOME)
  }
}
</script>

<style scoped lang="scss">
.tabs-view {
  height: 42px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  padding: 0 16px;
  overflow-x: auto;
  flex-shrink: 0;
}

.tabs-inner {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tab {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 10px;
  border-radius: 6px;
  border: 1px solid var(--line);
  font-size: 12px;
  color: var(--text-2);
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;

  &:hover {
    color: var(--brand);
    border-color: #c1e7d1;
  }

  &.active {
    background: var(--brand-light);
    border-color: #c1e7d1;
    color: var(--brand);
    font-weight: 600;
  }
}

.close {
  font-size: 12px;

  &:hover {
    color: var(--brand);
  }
}
</style>