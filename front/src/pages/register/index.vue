<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { registerAccount, getRegisterClasses } from '../../api/index'

const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  studentNo: '',
  phone: ''
})
const classes = ref([])
const classIndex = ref(-1)
const loading = ref(false)
const errorMsg = ref('')

const classText = computed(() => {
  if (classIndex.value < 0 || !classes.value[classIndex.value]) return '请选择班级（选填）'
  const c = classes.value[classIndex.value]
  return `${c.className}（${c.college}）`
})

onShow(() => {
  loadClasses()
})

async function loadClasses() {
  try {
    const list = await getRegisterClasses()
    classes.value = Array.isArray(list) ? list : []
  } catch (e) {
    classes.value = []
  }
}

function onClassChange(e) {
  classIndex.value = Number(e.detail.value)
}

function clearClass() {
  classIndex.value = -1
}

function goLogin() {
  uni.reLaunch({ url: '/pages/login/index' })
}

async function onSubmit() {
  if (loading.value) return
  errorMsg.value = ''
  const f = form.value
  const username = f.username.trim()
  const realName = f.realName.trim()
  const studentNo = f.studentNo.trim()
  const phone = f.phone.trim()
  if (!/^[A-Za-z0-9_]{3,20}$/.test(username)) {
    errorMsg.value = '账号需为 3~20 位字母、数字或下划线'
    return
  }
  if (f.password.length < 6 || f.password.length > 20) {
    errorMsg.value = '密码长度需为 6~20 位'
    return
  }
  if (f.password !== f.confirmPassword) {
    errorMsg.value = '两次输入的密码不一致'
    return
  }
  if (!realName) {
    errorMsg.value = '请输入真实姓名'
    return
  }
  if (!studentNo) {
    errorMsg.value = '请输入学号'
    return
  }
  if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
    errorMsg.value = '手机号格式不正确'
    return
  }
  const classId = classIndex.value >= 0 && classes.value[classIndex.value] ? classes.value[classIndex.value].id : null
  loading.value = true
  try {
    await registerAccount({
      username,
      password: f.password,
      confirmPassword: f.confirmPassword,
      realName,
      studentNo,
      phone,
      classId
    })
    uni.showToast({ title: '注册成功，请登录', icon: 'success' })
    setTimeout(goLogin, 800)
  } catch (e) {
    errorMsg.value = (e && e.message) || '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <view class="page register">
    <view class="register__head">
      <text class="register__title">注册学生账号</text>
      <text class="register__sub">注册后可登录 H5 完成打卡、请假、查成绩等操作</text>
    </view>

    <view class="card register__card">
      <view class="register__field">
        <text class="register__label">账号</text>
        <input v-model="form.username" class="register__input" placeholder="3~20 位字母、数字或下划线" placeholder-class="register__ph" maxlength="20" />
      </view>
      <view class="divider" />
      <view class="register__field">
        <text class="register__label">密码</text>
        <input v-model="form.password" class="register__input" password placeholder="6~20 位密码" placeholder-class="register__ph" maxlength="20" />
      </view>
      <view class="divider" />
      <view class="register__field">
        <text class="register__label">确认密码</text>
        <input v-model="form.confirmPassword" class="register__input" password placeholder="请再次输入密码" placeholder-class="register__ph" maxlength="20" />
      </view>
      <view class="divider" />
      <view class="register__field">
        <text class="register__label">真实姓名</text>
        <input v-model="form.realName" class="register__input" placeholder="请输入真实姓名" placeholder-class="register__ph" maxlength="50" />
      </view>
      <view class="divider" />
      <view class="register__field">
        <text class="register__label">学号</text>
        <input v-model="form.studentNo" class="register__input" placeholder="请输入学号" placeholder-class="register__ph" maxlength="30" />
      </view>
      <view class="divider" />
      <view class="register__field">
        <text class="register__label">手机号</text>
        <input v-model="form.phone" class="register__input" type="number" placeholder="选填，11 位手机号" placeholder-class="register__ph" maxlength="11" />
      </view>
      <view class="divider" />
      <picker :range="classes" range-key="className" :value="classIndex" @change="onClassChange">
        <view class="register__field">
          <text class="register__label">班级</text>
          <text class="register__picker" :class="{ 'is-empty': classIndex < 0 }">{{ classText }}</text>
          <text v-if="classIndex >= 0" class="register__clear press" @tap.stop="clearClass">清除</text>
        </view>
      </picker>
    </view>

    <text v-if="errorMsg" class="register__error">{{ errorMsg }}</text>

    <view class="btn btn--primary press register__btn" :class="{ 'btn--disabled': loading }" @tap="onSubmit">
      {{ loading ? '注册中…' : '注 册' }}
    </view>

    <view class="register__footer">
      <text class="register__link press" @tap="goLogin">已有账号？返回登录</text>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.register {
  padding: 0 40rpx 60rpx;
  background: linear-gradient(180deg, #eaf7f0 0%, #f6fbf7 30%, #ffffff 100%);
}

.register__head {
  padding: 96rpx 8rpx 36rpx;
  display: flex;
  flex-direction: column;
}

.register__title {
  font-size: 46rpx;
  font-weight: 700;
  color: #1f2d3d;
}

.register__sub {
  margin-top: 14rpx;
  font-size: 26rpx;
  color: #8a94a6;
}

.register__card {
  padding: 8rpx 32rpx;
}

.register__field {
  display: flex;
  align-items: center;
  min-height: 104rpx;
}

.register__label {
  width: 150rpx;
  flex-shrink: 0;
  font-size: 28rpx;
  color: #1f2d3d;
}

.register__input {
  flex: 1;
  min-width: 0;
  height: 72rpx;
  font-size: 28rpx;
  color: #1f2d3d;
}

.register__ph {
  color: #b9c3bd;
  font-size: 26rpx;
}

.register__picker {
  flex: 1;
  min-width: 0;
  font-size: 28rpx;
  color: #1f2d3d;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.register__picker.is-empty {
  color: #b9c3bd;
  font-size: 26rpx;
}

.register__clear {
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #8a94a6;
}

.register__error {
  display: block;
  margin-top: 20rpx;
  padding: 0 8rpx;
  font-size: 24rpx;
  color: #e4584f;
}

.register__btn {
  margin-top: 44rpx;
}

.register__footer {
  margin-top: 30rpx;
  display: flex;
  justify-content: center;
}

.register__link {
  font-size: 26rpx;
  color: #3aac6e;
}
</style>
