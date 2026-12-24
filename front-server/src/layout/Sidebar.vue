<template>
  <aside class="sidebar" :class="{ 'is-collapse': collapse }">
    <div class="brand">
      <div class="brand-logo">农</div>
      <div v-show="!collapse" class="brand-text">
        <div class="brand-name">河南农业大学</div>
        <div class="brand-sub">智慧考勤管理后台</div>
      </div>
    </div>

    <el-scrollbar class="menu-wrap">
      <el-menu
        :default-active="activeMenu"
        :collapse="collapse"
        :collapse-transition="false"
        unique-opened
        router
        class="side-menu"
      >
        <template v-for="node in menuItems" :key="node.id">
          <el-sub-menu v-if="node.children.length" :index="`group-${node.id}`">
            <template #title>
              <el-icon v-if="node.icon"><component :is="node.icon" /></el-icon>
              <span>{{ node.menuName }}</span>
            </template>
            <el-menu-item v-for="child in node.children" :key="child.path" :index="child.path">
              {{ child.menuName }}
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="node.path">
            <el-icon v-if="node.icon"><component :is="node.icon" /></el-icon>
            <template #title>{{ node.menuName }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>

    <div v-show="!collapse" class="sidebar-footer">
      <span class="dot"></span>
      系统运行正常
    </div>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { usePermissionStore } from '@/store/permission'

defineProps({
  collapse: {
    type: Boolean,
    default: false
  }
})

const route = useRoute()
const permission = usePermissionStore()
const activeMenu = computed(() => route.path)

/** 目录下只展示可见菜单，按钮（F）不进入侧边栏 */
const visibleMenus = (nodes) =>
  (nodes || [])
    .filter((node) => node.menuType !== 'F' && node.visible !== 0)
    .map((node) => {
      const children = visibleMenus(node.children).filter((child) => child.menuType === 'C')
      return { ...node, children }
    })

/** 侧边栏菜单完全由后端菜单树驱动（sys_menu + sys_role_menu） */
const menuItems = computed(() => visibleMenus(permission.menus))
</script>

<style scoped lang="scss">
.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: 224px;
  background: #fff;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  z-index: 100;
  transition: width 0.24s ease;
  overflow: hidden;
}

.sidebar.is-collapse {
  width: 68px;
}

.brand {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid var(--line);
  flex-shrink: 0;
}

.brand-logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3aac6e, #63c48f);
  color: #fff;
  font-weight: 700;
  font-size: 17px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.brand-text {
  min-width: 0;
}

.brand-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-1);
  white-space: nowrap;
}

.brand-sub {
  font-size: 11px;
  color: var(--text-3);
  white-space: nowrap;
  margin-top: 2px;
}

.menu-wrap {
  flex: 1;
  min-height: 0;
  padding: 10px 10px 0;
}

.side-menu {
  border-right: none;
  background: transparent;

  :deep(.el-menu-item),
  :deep(.el-sub-menu__title) {
    height: 44px;
    line-height: 44px;
    margin-bottom: 4px;
    border-radius: 10px;
    color: var(--text-2);
    font-size: 14px;
    padding-left: 14px !important;
  }

  :deep(.el-menu-item:hover),
  :deep(.el-sub-menu__title:hover) {
    background: #f4faf6;
    color: var(--brand);
  }

  :deep(.el-menu-item.is-active) {
    background: var(--brand-light);
    color: var(--brand);
    font-weight: 600;
  }

  :deep(.el-menu-item.is-active::before) {
    content: '';
    position: absolute;
    left: 0;
    top: 10px;
    bottom: 10px;
    width: 3px;
    border-radius: 0 2px 2px 0;
    background: var(--brand);
  }

  :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
    color: var(--brand);
  }

  :deep(.el-sub-menu .el-menu-item) {
    min-width: auto;
    padding-left: 46px !important;
    height: 40px;
    line-height: 40px;
    font-size: 13px;
  }

  :deep(.el-icon) {
    font-size: 17px;
  }
}

.sidebar-footer {
  height: 46px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 20px;
  font-size: 12px;
  color: var(--text-3);
  border-top: 1px solid var(--line);
  flex-shrink: 0;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--brand);
  box-shadow: 0 0 0 3px rgba(58, 172, 110, 0.16);
}
</style>