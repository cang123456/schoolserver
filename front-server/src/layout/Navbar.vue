<template>
  <header class="navbar">
    <div class="left">
      <el-icon class="collapse-btn" @click="emit('toggle')">
        <Expand v-if="collapse" />
        <Fold v-else />
      </el-icon>
      <el-breadcrumb separator="/">
        <el-breadcrumb-item v-for="(item, index) in breadcrumb" :key="index">
          {{ item }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="right">
      <el-icon class="nav-action" :title="isFullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
        <Aim v-if="isFullscreen" />
        <FullScreen v-else />
      </el-icon>
      <el-tag size="small" effect="plain" round class="role-tag">{{ userStore.roleName }}</el-tag>
      <el-dropdown trigger="click" @command="handleCommand">
        <div class="user">
          <el-avatar :size="30" class="avatar">{{ avatarText }}</el-avatar>
          <span class="user-name">{{ userStore.displayName }}</span>
          <el-icon class="arrow"><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
            <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { User, SwitchButton, FullScreen, Aim } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

defineProps({
  collapse: {
    type: Boolean,
    default: false
  }
})
const emit = defineEmits(['toggle'])

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const breadcrumb = computed(() => route.meta.breadcrumb || [route.meta.title || '工作台'])
const avatarText = computed(() => (userStore.displayName || '管').slice(0, 1))

/** 全屏切换 */
const isFullscreen = ref(false)
const syncFullscreen = () => {
  isFullscreen.value = !!document.fullscreenElement
}
const toggleFullscreen = () => {
  if (document.fullscreenElement) {
    document.exitFullscreen()
  } else {
    document.documentElement.requestFullscreen?.()
  }
}

onMounted(() => document.addEventListener('fullscreenchange', syncFullscreen))
onUnmounted(() => document.removeEventListener('fullscreenchange', syncFullscreen))

const handleCommand = async (command) => {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        type: 'warning',
        confirmButtonText: '退出',
        cancelButtonText: '取消'
      })
    } catch (e) {
      return
    }
    await userStore.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<style scoped lang="scss">
.navbar {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 90;
}

.left {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.collapse-btn {
  font-size: 19px;
  color: var(--text-2);
  cursor: pointer;
  padding: 6px;
  border-radius: 8px;
  transition: all 0.2s;

  &:hover {
    background: var(--brand-light);
    color: var(--brand);
  }
}

:deep(.el-breadcrumb__inner) {
  color: var(--text-3);
  font-weight: 400;
}

:deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--text-1);
  font-weight: 600;
}

.right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.role-tag {
  color: var(--brand);
  border-color: #c1e7d1;
  background: var(--brand-light);
}

.nav-action {
  font-size: 18px;
  color: var(--text-2);
  cursor: pointer;
  padding: 6px;
  border-radius: 8px;
  transition: all 0.2s;

  &:hover {
    background: var(--brand-light);
    color: var(--brand);
  }
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 20px;
  transition: background 0.2s;

  &:hover {
    background: #f4faf6;
  }
}

.avatar {
  background: linear-gradient(135deg, #3aac6e, #63c48f);
  color: #fff;
  font-size: 13px;
}

.user-name {
  font-size: 14px;
  color: var(--text-1);
}

.arrow {
  font-size: 12px;
  color: var(--text-3);
}
</style>