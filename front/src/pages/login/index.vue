<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { login } from '../../api/index'
import { DEMO_ACCOUNT, TOKEN_KEY } from '../../config'

const username = ref('')
const password = ref('')
const showPwd = ref(false)
const loading = ref(false)
const errorMsg = ref('')

onShow(() => {
  // 已有登录态直接进入首页
  if (uni.getStorageSync(TOKEN_KEY)) {
    uni.reLaunch({ url: '/pages/index/index' })
  }
})

function togglePwd() {
  showPwd.value = !showPwd.value
}

function fillDemo() {
  username.value = DEMO_ACCOUNT.username
  password.value = DEMO_ACCOUNT.password
  errorMsg.value = ''
}

function goRegister() {
  uni.navigateTo({ url: '/pages/register/index' })
}

async function onSubmit() {
  if (loading.value) return
  errorMsg.value = ''
  const u = username.value.trim()
  if (!u) {
    errorMsg.value = '请输入账号'
    return
  }
  if (!password.value) {
    errorMsg.value = '请输入密码'
    return
  }
  loading.value = true
  try {
    await login({ username: u, password: password.value })
    uni.showToast({ title: '登录成功', icon: 'success' })
    uni.reLaunch({ url: '/pages/index/index' })
  } catch (e) {
    errorMsg.value = (e && e.message) || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <view class="page login">
    <view class="login__head">
      <view class="login__logo">
        <text class="login__logo-text">农</text>
      </view>
      <text class="login__title">河南农大智慧考勤</text>
      <text class="login__sub">学生 / 教师统一登录入口</text>
    </view>

    <view class="card login__card">
      <view class="login__field">
        <text class="login__label">账号</text>
        <input
          v-model="username"
          class="login__input"
          placeholder="请输入账号 / 学号账号"
          placeholder-class="login__ph"
          maxlength="20"
          confirm-type="next"
        />
      </view>
      <view class="divider" />
      <view class="login__field">
        <text class="login__label">密码</text>
        <input
          v-model="password"
          class="login__input"
          :password="!showPwd"
          placeholder="请输入密码"
          placeholder-class="login__ph"
          maxlength="20"
          confirm-type="done"
          @confirm="onSubmit"
        />
        <text class="login__toggle press" @tap="togglePwd">{{ showPwd ? '隐藏' : '显示' }}</text>
      </view>

      <text v-if="errorMsg" class="login__error">{{ errorMsg }}</text>

      <view class="btn btn--primary press login__btn" :class="{ 'btn--disabled': loading }" @tap="onSubmit">
        {{ loading ? '登录中…' : '登 录' }}
      </view>

      <view class="login__links">
        <text class="login__link press" @tap="fillDemo">填入演示账号</text>
        <text class="login__link press" @tap="goRegister">还没有账号？立即注册</text>
      </view>
    </view>

    <text class="login__tip">演示账号：{{ DEMO_ACCOUNT.username }} / {{ DEMO_ACCOUNT.password }}（学生、教师账号均可登录）</text>
  </view>
</template>

<style lang="scss" scoped>
.login {
  min-height: 100vh;
  padding: 0 48rpx;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: linear-gradient(180deg, #eaf7f0 0%, #f6fbf7 46%, #ffffff 100%);
}

.login__head {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 56rpx;
}

.login__logo {
  width: 128rpx;
  height: 128rpx;
  border-radius: 36rpx;
  background: linear-gradient(135deg, #5fd08e 0%, #2e9e62 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 16rpx 34rpx rgba(46, 158, 98, 0.28);
}

.login__logo-text {
  font-size: 64rpx;
  font-weight: 700;
  color: #ffffff;
}

.login__title {
  margin-top: 28rpx;
  font-size: 44rpx;
  font-weight: 700;
  color: #1f2d3d;
}

.login__sub {
  margin-top: 12rpx;
  font-size: 26rpx;
  color: #8a94a6;
}

.login__card {
  padding: 20rpx 34rpx 40rpx;
}

.login__field {
  display: flex;
  align-items: center;
  height: 108rpx;
}

.login__label {
  width: 110rpx;
  font-size: 28rpx;
  color: #1f2d3d;
}

.login__input {
  flex: 1;
  min-width: 0;
  height: 72rpx;
  font-size: 28rpx;
  color: #1f2d3d;
}

.login__ph {
  color: #b9c3bd;
  font-size: 26rpx;
}

.login__toggle {
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #3aac6e;
}

.login__error {
  display: block;
  margin-top: 12rpx;
  padding: 0 4rpx;
  font-size: 24rpx;
  color: #e4584f;
}

.login__btn {
  margin-top: 40rpx;
}

.login__links {
  margin-top: 28rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.login__link {
  font-size: 24rpx;
  color: #3aac6e;
}

.login__tip {
  margin-top: 36rpx;
  text-align: center;
  font-size: 22rpx;
  color: #9aa5b1;
}
</style>
