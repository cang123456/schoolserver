import { defineStore } from 'pinia'
import { getMenus, getPerms } from '@/api/system'

/**
 * 权限与菜单：登录后拉取当前角色的菜单树与权限标识
 * 菜单用于侧边栏与动态路由，权限标识用于 v-permi 指令控制按钮显隐
 */
export const usePermissionStore = defineStore('permission', {
  state: () => ({
    menus: [],
    perms: [],
    loaded: false
  }),
  getters: {
    /** 是否拥有某个权限标识（空值表示不需要权限） */
    hasPerm: (state) => (perm) => !perm || state.perms.includes(perm)
  },
  actions: {
    async loadAccess() {
      try {
        this.menus = await getMenus()
      } catch (e) {
        this.menus = []
      }
      try {
        this.perms = await getPerms()
      } catch (e) {
        this.perms = []
      }
      this.loaded = true
    },
    reset() {
      this.menus = []
      this.perms = []
      this.loaded = false
    }
  }
})