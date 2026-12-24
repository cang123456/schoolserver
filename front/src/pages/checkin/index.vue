<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import Popup from '../../components/Popup.vue'
import { getCheckinActions, checkIn } from '../../api/index'
import { getFaceStatus } from '../../api/face'

const actions = ref([])
const doneMap = ref({})
const showScan = ref(false)
const showApply = ref(false)
const applying = ref(false)
const form = ref({
  date: '2026-12-20',
  courseIndex: 0,
  course: '高等数学（A）',
  reason: ''
})
const courseOptions = ['高等数学（A）', '数据结构', '大学英语（三）', '计算机组成原理']

onShow(() => {
  loadData()
})

async function loadData() {
  actions.value = await getCheckinActions()
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

async function doAction(item) {
  if (doneMap.value[item.id]) {
    uni.showToast({ title: `${item.name}已完成`, icon: 'none' })
    return
  }
  if (item.id === 'scan') {
    showScan.value = true
    setTimeout(() => {
      showScan.value = false
      doneMap.value = Object.assign({}, doneMap.value, { [item.id]: true })
      uni.showToast({ title: '扫码签到成功', icon: 'success' })
    }, 1800)
    return
  }
  if (item.id === 'one-key') {
    uni.showLoading({ title: '正在签到', mask: true })
    await delay(1000)
    uni.hideLoading()
    const all = {}
    actions.value.forEach((a) => {
      all[a.id] = true
    })
    doneMap.value = all
    uni.showToast({ title: '一键签到成功', icon: 'success' })
    return
  }
  if (item.id === 'face') {
    openFace()
    return
  }
  const titleMap = {
    'location-in': '正在校验定位',
    'location-out': '正在校验定位',
    'attendance-in': '正在核验考勤'
  }
  uni.showLoading({ title: titleMap[item.id] || '处理中', mask: true })
  await delay(900)
  uni.hideLoading()
  doneMap.value = Object.assign({}, doneMap.value, { [item.id]: true })
  const okMap = {
    'location-in': '定位成功，已签到',
    'location-out': '定位成功，已签退',
    'attendance-in': '考勤签到成功'
  }
  uni.showToast({ title: okMap[item.id] || '操作成功', icon: 'success' })
}

/** 打开人脸打卡：未开启人脸能力时走普通打卡，已开启统一进入独立人脸打卡页 */
async function openFace() {
  let status = null
  try {
    status = await getFaceStatus()
  } catch (e) {
    status = null
  }
  if (!status || status.enabled === false) {
    uni.showLoading({ title: '正在打卡', mask: true })
    try {
      const res = await checkIn()
      doneMap.value = Object.assign({}, doneMap.value, { face: true })
      uni.hideLoading()
      uni.showToast({ title: res.message || '打卡成功', icon: 'success' })
    } catch (e) {
      uni.hideLoading()
    }
    return
  }
  uni.navigateTo({ url: '/pages/face/index' })
}

function openApply() {
  showApply.value = true
}

function onCourseChange(e) {
  const index = Number(e.detail.value)
  form.value.courseIndex = index
  form.value.course = courseOptions[index]
}

function onRight() {
  uni.showToast({ title: '打卡记录已折叠', icon: 'none' })
}

async function submitApply() {
  if (!form.value.reason.trim()) {
    uni.showToast({ title: '请填写补卡原因', icon: 'none' })
    return
  }
  applying.value = true
  await delay(700)
  applying.value = false
  showApply.value = false
  form.value.reason = ''
  uni.showToast({ title: '补卡申请已提交', icon: 'success' })
}
</script>

<template>
  <view class="page">
    <NavBar title="考勤打卡" @right="onRight" />

    <view class="wrap">
      <view class="banner">
        <text class="banner__title">考勤打卡</text>
        <text class="banner__sub">请在规定时间内完成签到</text>
        <view class="banner__dots">
          <view class="banner__dot" />
          <view class="banner__dot" />
          <view class="banner__dot banner__dot--big" />
        </view>
      </view>

      <view class="grid">
        <view
          v-for="item in actions"
          :key="item.id"
          class="grid__item card press"
          @tap="doAction(item)"
        >
          <view class="grid__icon" :style="{ background: item.bg }">
            <AppIcon :name="item.icon" :size="46" :color="item.color" :stroke="1.9" />
          </view>
          <text class="grid__name">{{ item.name }}</text>
          <text v-if="doneMap[item.id]" class="grid__badge">已完成</text>
        </view>
      </view>

      <view class="tip">
        <AppIcon name="wifi" :size="30" color="#3AAC6E" />
        <text>当前已连接校园网 iHNAU-Stu，定位校验已开启</text>
      </view>
    </view>

    <view class="bottom">
      <view class="bottom__btn press" @tap="openApply">补卡申请</view>
    </view>

    <!-- 扫码动画 -->
    <Popup v-model:show="showScan" title="扫码签到" :mask-closable="false" :show-close="false">
      <view class="scan">
        <view class="scan__frame">
          <view class="scan__corner scan__corner--tl" />
          <view class="scan__corner scan__corner--tr" />
          <view class="scan__corner scan__corner--bl" />
          <view class="scan__corner scan__corner--br" />
          <view class="scan__line" />
          <AppIcon name="scan" :size="120" color="#D9E8DF" :stroke="1.2" />
        </view>
        <text class="scan__tip">正在识别签到二维码…</text>
      </view>
    </Popup>

    <!-- 补卡申请 -->
    <Popup v-model:show="showApply" title="补卡申请">
      <view class="apply">
        <picker mode="date" :value="form.date" @change="form.date = $event.detail.value">
          <view class="field">
            <text class="field__label">补卡日期</text>
            <view class="field__value">
              <text class="apply__value">{{ form.date }}</text>
              <AppIcon name="chevron-right" :size="26" color="#B4BCC8" />
            </view>
          </view>
        </picker>
        <picker :range="courseOptions" :value="form.courseIndex" @change="onCourseChange">
          <view class="field">
            <text class="field__label">补卡课程</text>
            <view class="field__value">
              <text class="apply__value">{{ form.course }}</text>
              <AppIcon name="chevron-right" :size="26" color="#B4BCC8" />
            </view>
          </view>
        </picker>
        <view class="apply__label">补卡原因</view>
        <textarea
          v-model="form.reason"
          class="apply__textarea"
          placeholder="请简要说明补卡原因（必填）"
          placeholder-class="apply__placeholder"
          maxlength="120"
        />
      </view>
      <template #foot>
        <view
          class="btn press"
          :class="applying ? 'btn--disabled' : 'btn--primary'"
          @tap="submitApply"
        >
          {{ applying ? '提交中…' : '提交申请' }}
        </view>
      </template>
    </Popup>
  </view>
</template>

<style lang="scss" scoped>
.page {
  padding-bottom: 200rpx;
}

.banner {
  position: relative;
  margin-top: 8rpx;
  height: 230rpx;
  border-radius: $radius;
  background: $grad-green;
  padding: 36rpx 32rpx 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.banner__title {
  font-size: 40rpx;
  font-weight: 700;
  color: #ffffff;
}

.banner__sub {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.85);
}

.banner__dots {
  position: absolute;
  right: 40rpx;
  top: 54rpx;
  display: flex;
  align-items: center;
}

.banner__dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.35);
  margin-left: 12rpx;

  &--big {
    width: 44rpx;
    height: 44rpx;
    background-color: rgba(255, 255, 255, 0.18);
  }
}

.grid {
  margin-top: -60rpx;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.grid__item {
  position: relative;
  width: 331rpx;
  height: 210rpx;
  margin-bottom: $gap;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.grid__icon {
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.grid__name {
  margin-top: 18rpx;
  font-size: 28rpx;
  color: $c-text;
}

.grid__badge {
  position: absolute;
  right: 18rpx;
  top: 16rpx;
  font-size: 20rpx;
  color: $c-primary;
  background-color: $c-primary-light;
  border-radius: 999rpx;
  padding: 4rpx 12rpx;
}

.tip {
  display: flex;
  align-items: center;
  margin-top: 8rpx;
  padding: 20rpx 24rpx;
  border-radius: 16rpx;
  background-color: $c-primary-light;
  font-size: 22rpx;
  color: $c-primary-dark;

  text {
    margin-left: 10rpx;
  }
}

.bottom {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20rpx 32rpx calc(24rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background-color: rgba(255, 255, 255, 0.96);
  box-shadow: $shadow-up;
}

.bottom__btn {
  height: 96rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  border: 2rpx solid $c-line;
  box-shadow: 0 8rpx 20rpx rgba(31, 45, 61, 0.06);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
}

.scan {
  padding: 20rpx 0 60rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.scan__frame {
  position: relative;
  width: 380rpx;
  height: 380rpx;
  border-radius: 24rpx;
  background-color: #f6fbf7;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.scan__corner {
  position: absolute;
  width: 46rpx;
  height: 46rpx;
  border: 6rpx solid $c-primary;
  border-radius: 8rpx;

  &--tl {
    left: 20rpx;
    top: 20rpx;
    border-right: none;
    border-bottom: none;
  }

  &--tr {
    right: 20rpx;
    top: 20rpx;
    border-left: none;
    border-bottom: none;
  }

  &--bl {
    left: 20rpx;
    bottom: 20rpx;
    border-right: none;
    border-top: none;
  }

  &--br {
    right: 20rpx;
    bottom: 20rpx;
    border-left: none;
    border-top: none;
  }
}

.scan__line {
  position: absolute;
  left: 30rpx;
  right: 30rpx;
  height: 4rpx;
  border-radius: 4rpx;
  background: linear-gradient(90deg, rgba(58, 172, 110, 0), #3aac6e, rgba(58, 172, 110, 0));
  box-shadow: 0 0 16rpx rgba(58, 172, 110, 0.6);
  animation: scan-move 1.6s ease-in-out infinite;
}

.scan__tip {
  margin-top: 28rpx;
  font-size: 26rpx;
  color: $c-text-sub;
}

@keyframes scan-move {
  0% {
    top: 30rpx;
  }
  50% {
    top: 340rpx;
  }
  100% {
    top: 30rpx;
  }
}

.apply__value {
  font-size: 26rpx;
  color: $c-text;
  margin-right: 6rpx;
}

.apply__label {
  margin-top: 12rpx;
  font-size: 28rpx;
  color: $c-text;
}

.apply__textarea {
  width: 100%;
  height: 180rpx;
  margin-top: 16rpx;
  padding: 20rpx;
  border-radius: 16rpx;
  background-color: #f7faf8;
  font-size: 26rpx;
  color: $c-text;
  box-sizing: border-box;
}

.apply__placeholder {
  color: $c-text-placeholder;
  font-size: 26rpx;
}
</style>