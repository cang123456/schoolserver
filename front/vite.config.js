import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig({
  plugins: [uni()],
  server: {
    port: 5173,
    host: true,
    proxy: {
      // H5 dev 走代理访问后端，避免浏览器跨域预检被后端登录拦截器返回 401
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})