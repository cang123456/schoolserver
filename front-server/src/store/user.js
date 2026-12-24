import { defineStore } from 'pinia'
import { login as loginApi, getUserInfo, logout as logoutApi } from '@/api/auth'
import { usePermissionStore } from '@/store/permission'

const TOKEN_KEY = 'token'
const USER_KEY = 'userInfo'

const readUser = () => {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readUser()
  }),
  getters: {
    isLogin: (state) => !!state.token,
    username: (state) => state.userInfo?.username || '',
    displayName: (state) => state.userInfo?.realName || state.userInfo?.username || '未登录',
    role: (state) => state.userInfo?.role || '',
    roleName: (state) => {
      const map = { admin: '管理员', teacher: '教师', student: '学生' }
      return map[state.userInfo?.role] || state.userInfo?.role || '管理员'
    }
  },
  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem(TOKEN_KEY, token)
    },
    setUserInfo(user) {
      this.userInfo = user
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    },
    async login(form) {
      const res = await loginApi({ username: form.username, password: form.password })
      this.setToken(res.token)
      this.setUserInfo(res.user)
      // 切换账号后需要重新拉取菜单与权限标识
      usePermissionStore().reset()
      return res
    },
    async getInfo() {
      const user = await getUserInfo()
      if (user) this.setUserInfo(user)
      return user
    },
    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 忽略退出接口异常，保证本地状态一定能清除
      }
      this.reset()
    },
    reset() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      usePermissionStore().reset()
    }
  }
})