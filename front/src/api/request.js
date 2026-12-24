import { BASE_URL, USE_MOCK, TOKEN_KEY, USER_KEY } from '../config'

/**
 * 最底层请求：不解包业务码、不做登录态处理
 * @returns {Promise<any>} 已解包 { code, msg, data } 后的 data；失败时 err 上带 statusCode
 */
function rawRequest(options = {}) {
  const { url, method = 'GET', data = {}, header = {}, loading = false, silent = false, timeout = 10000 } = options

  return new Promise((resolve, reject) => {
    if (loading) uni.showLoading({ title: '加载中', mask: true })

    const token = uni.getStorageSync(TOKEN_KEY)
    const headers = Object.assign(
      { 'Content-Type': 'application/json' },
      token ? { Authorization: `Bearer ${token}` } : {},
      header
    )

    uni.request({
      url: /^https?:/.test(url) ? url : BASE_URL + url,
      method,
      data,
      header: headers,
      timeout,
      success: (res) => {
        const body = res.data
        if (res.statusCode >= 200 && res.statusCode < 300) {
          if (body && typeof body === 'object' && 'code' in body) {
            if (body.code === 0 || body.code === 200) {
              resolve(body.data)
            } else {
              const err = new Error(body.msg || '请求失败')
              err.code = body.code
              if (!silent) uni.showToast({ title: body.msg || '请求失败', icon: 'none' })
              reject(err)
            }
          } else {
            resolve(body)
          }
        } else {
          const err = new Error(`HTTP ${res.statusCode}`)
          err.statusCode = res.statusCode
          err.body = body
          // 401 交由上层清理登录态并跳转登录页，避免重复提示
          if (!silent && res.statusCode !== 401) {
            uni.showToast({ title: `服务异常(${res.statusCode})`, icon: 'none' })
          }
          reject(err)
        }
      },
      fail: (err) => {
        if (!silent) uni.showToast({ title: '网络连接失败', icon: 'none' })
        reject(err)
      },
      complete: () => {
        if (loading) uni.hideLoading()
      }
    })
  })
}

/** 清除登录态（配合退出登录 / 登录失效） */
export function clearToken() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
}

/** 确保本地存在 token（不再自动使用演示账号登录，未登录由页面跳转登录页） */
export function ensureToken() {
  const token = uni.getStorageSync(TOKEN_KEY)
  return token ? Promise.resolve(token) : Promise.reject(new Error('未登录'))
}

/** 跳转登录页（防抖，避免并发 401 触发多次跳转） */
let redirecting = false
export function redirectToLogin() {
  clearToken()
  if (redirecting) return
  redirecting = true
  uni.reLaunch({
    url: '/pages/login/index',
    complete: () => {
      setTimeout(() => {
        redirecting = false
      }, 500)
    }
  })
}

/**
 * 统一请求封装：自动补充 token，401 时清除登录态并跳转登录页
 * @param {Object} options { url, method, data, header, loading, silent }
 * @returns {Promise<any>} 已解包 { code, msg, data } 后的 data
 */
export function request(options = {}) {
  if (USE_MOCK) return rawRequest(options)
  return rawRequest(options).catch((err) => {
    // 登录接口本身的业务失败不是登录失效，不跳转
    if (err && err.statusCode === 401 && !/\/auth\/login$/.test(options.url || '')) {
      redirectToLogin()
    }
    throw err
  })
}

export const get = (url, data, options = {}) => request({ url, method: 'GET', data, ...options })
export const post = (url, data, options = {}) => request({ url, method: 'POST', data, ...options })
export const put = (url, data, options = {}) => request({ url, method: 'PUT', data, ...options })
export const del = (url, data, options = {}) => request({ url, method: 'DELETE', data, ...options })

/**
 * 上传文件到后端（请假佐证材料等）
 * @param {string} filePath uni.chooseImage / chooseFile 返回的临时路径
 * @returns {Promise<{url:string,name:string,size:number}>} url 为相对 context-path 的地址
 */
export function uploadFile(filePath) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync(TOKEN_KEY)
    uni.uploadFile({
      url: `${BASE_URL}/system/file/upload`,
      filePath,
      name: 'file',
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success: (res) => {
        let body = null
        try {
          body = typeof res.data === 'string' ? JSON.parse(res.data) : res.data
        } catch (e) {
          body = null
        }
        if (res.statusCode === 200 && body && body.code === 200) {
          resolve(body.data)
          return
        }
        const msg = (body && body.msg) || `上传失败(${res.statusCode})`
        uni.showToast({ title: msg, icon: 'none' })
        reject(new Error(msg))
      },
      fail: (err) => {
        uni.showToast({ title: '上传失败，请检查网络', icon: 'none' })
        reject(err)
      }
    })
  })
}

export default request
