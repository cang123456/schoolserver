import axios from 'axios'
import { ElMessage } from 'element-plus'
import { mockRequest } from '@/mock'

const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000
})

// mock 模式下替换 axios 适配器：不走网络，直接由 mock 调度器返回数据
if (USE_MOCK) {
  service.defaults.adapter = async (config) => {
    const res = await mockRequest({
      method: config.method,
      url: `${config.baseURL || ''}${config.url || ''}`,
      params: config.params,
      data: config.data,
      headers: config.headers
    })
    return {
      data: res,
      status: 200,
      statusText: 'OK',
      headers: {},
      config
    }
  }
}

service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (!res || typeof res.code === 'undefined') {
      return res
    }
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      if (!location.pathname.includes('/login')) {
        location.href = '/login'
      }
      return Promise.reject(new Error(res.msg || '登录已过期'))
    }
    ElMessage.error(res.msg || '请求失败')
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      ElMessage.error('登录已过期，请重新登录')
      if (!location.pathname.includes('/login')) {
        location.href = '/login'
      }
    } else {
      ElMessage.error(error.response?.data?.msg || error.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export const get = (url, params) => service.get(url, { params })
export const post = (url, data) => service.post(url, data)
export const put = (url, data) => service.put(url, data)
export const del = (url, params) => service.delete(url, { params })

export default service