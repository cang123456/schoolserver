/** 后端接口地址配置 */
/* 原生端（微信小程序 / App）直连后端；H5 端走 vite dev 代理，避免浏览器跨域预检被后端登录拦截器拦截 */
let baseUrl = 'http://localhost:8080/api'
// #ifdef H5
baseUrl = '/api'
// #endif

export const BASE_URL = baseUrl

/** 是否使用本地 mock 数据（false：真实请求后端；true：后端未启动也能完整演示） */
export const USE_MOCK = false

/** 演示账号（后端种子数据，student2 ~ student40 密码相同，均可用于登录页快速填入） */
export const DEMO_ACCOUNT = {
  username: 'student',
  password: '123456'
}

/** 本地缓存键 */
export const TOKEN_KEY = 'token'
export const USER_KEY = 'userInfo'