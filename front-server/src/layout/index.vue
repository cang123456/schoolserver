<template>
  <div class="layout">
    <Sidebar :collapse="collapse" />
    <div class="layout-body" :class="{ 'is-collapsed': collapse }">
      <Navbar :collapse="collapse" @toggle="toggle" />
      <TabsView />
      <main class="layout-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import Sidebar from './Sidebar.vue'
import Navbar from './Navbar.vue'
import TabsView from './TabsView.vue'
import { useUserStore } from '@/store/user'

const collapse = ref(localStorage.getItem('sidebarCollapse') === 'true')
const userStore = useUserStore()

const toggle = () => {
  collapse.value = !collapse.value
  localStorage.setItem('sidebarCollapse', String(collapse.value))
}

onMounted(() => {
  if (userStore.token && !userStore.userInfo) {
    userStore.getInfo().catch(() => {})
  }
})
</script>

<style scoped lang="scss">
.layout {
  display: flex;
  min-height: 100vh;
  background: var(--page-bg);
}

.layout-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  margin-left: 224px;
  transition: margin-left 0.24s ease;
}

.layout-body.is-collapsed {
  margin-left: 68px;
}

.layout-content {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
}
</style>