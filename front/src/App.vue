<script setup>
import { onLaunch } from '@dcloudio/uni-app'
import { TOKEN_KEY } from './config'

/** 免登录页面 */
const PUBLIC_PAGES = ['pages/login/index', 'pages/register/index']

function isPublic(url) {
  const path = String(url || '').replace(/^\//, '')
  return PUBLIC_PAGES.some((p) => path.indexOf(p) === 0)
}

function hasToken() {
  return !!uni.getStorageSync(TOKEN_KEY)
}

/** 拦截页面跳转：未登录只能进入登录/注册页 */
function setupGuard() {
  const methods = ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab']
  methods.forEach((method) => {
    uni.addInterceptor(method, {
      invoke(args) {
        if (!hasToken() && args && args.url && !isPublic(args.url)) {
          uni.reLaunch({ url: '/pages/login/index' })
          return false
        }
        return args
      }
    })
  })
}

onLaunch(() => {
  setupGuard()
  if (hasToken()) return
  // H5 直接访问受保护页面地址时，启动即跳转登录页
  // #ifdef H5
  const hash = window.location.hash || ''
  const match = hash.match(/pages\/[^/]+\/index/)
  const route = match ? match[0] : ''
  if (route && PUBLIC_PAGES.indexOf(route) < 0) {
    uni.reLaunch({ url: '/pages/login/index' })
  }
  // #endif
})
</script>

<style lang="scss">
@import './styles/common.scss';

page {
  background-color: $c-bg;
  color: $c-text;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Helvetica Neue',
    'Microsoft YaHei', sans-serif;
  font-size: 28rpx;
  -webkit-font-smoothing: antialiased;
}

view,
text,
image,
scroll-view,
input,
textarea,
button {
  box-sizing: border-box;
}

/* #ifdef H5 */
uni-page-body {
  background-color: $c-bg;
}
/* #endif */
</style>
