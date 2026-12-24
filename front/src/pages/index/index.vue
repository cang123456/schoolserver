<script setup>
import { computed, ref, onUnmounted } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import Popup from '../../components/Popup.vue'
import { getTodayAttendance, getReminders, checkIn } from '../../api/index'
import { getFaceStatus } from '../../api/face'

const statusBar = (() => {
  try {
    return uni.getSystemInfoSync().statusBarHeight || 0
  } catch (e) {
    return 0
  }
})()

const today = ref({
  signInDone: false,
  signInTime: '',
  signOutDone: false,
  signOutTime: '',
  deadline: '08:00',
  location: '河南农业大学龙子湖校区·教学楼A',
  wifi: 'iHNAU-Stu'
})
const reminders = ref([])
const progress = ref(40)
const showConfirm = ref(false)
const submitting = ref(false)
let timer = null

onShow(() => {
  loadData()
})

async function loadData() {
  const [t, r] = await Promise.all([getTodayAttendance(), getReminders()])
  today.value = t
  reminders.value = r
  progress.value = t.signInDone ? (t.signOutDone ? 100 : 62) : 0
}

const signInText = computed(() =>
  today.value.signInDone ? `已签到 ${today.value.signInTime}` : '未签到'
)
const signOutText = computed(() =>
  today.value.signOutDone ? `已签退 ${today.value.signOutTime}` : '未签退'
)
const finished = computed(() => today.value.signInDone && today.value.signOutDone)

const ringSrc = computed(() => {
  const R = 128
  const C = 2 * Math.PI * R
  const p = Math.min(100, Math.max(0, progress.value)) / 100
  const greenLen = C * p
  const blueLen = C - greenLen
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 320">
  <circle cx="160" cy="160" r="${R}" fill="none" stroke="#EFF3F0" stroke-width="14" stroke-dasharray="2 7" stroke-linecap="round"/>
  <circle cx="160" cy="160" r="${R}" fill="none" stroke="#3AAC6E" stroke-width="22" stroke-dasharray="${greenLen} ${C}" stroke-linecap="round" transform="rotate(-90 160 160)"/>
  <circle cx="160" cy="160" r="${R}" fill="none" stroke="#3981ED" stroke-width="22" stroke-dasharray="${blueLen} ${C}" stroke-dashoffset="${-greenLen}" stroke-linecap="round" transform="rotate(-90 160 160)"/>
  </svg>`
  return `data:image/svg+xml,${encodeURIComponent(svg)}`
})

function goFace() {
  uni.navigateTo({ url: '/pages/face/index' })
}

async function openConfirm() {
  if (finished.value) {
    uni.showToast({ title: '今日已完成打卡', icon: 'none' })
    return
  }
  // 人脸识别开启时，普通打卡不带采集帧会被后端拒绝，统一引导到人脸打卡页
  try {
    const st = await getFaceStatus()
    if (st && st.enabled !== false) {
      uni.showToast({ title: '已开启人脸识别，请完成刷脸打卡', icon: 'none' })
      uni.navigateTo({ url: '/pages/face/index' })
      return
    }
  } catch (e) {
    // 状态获取失败时按原流程继续
  }
  showConfirm.value = true
}

function animateTo(target) {
  if (timer) clearInterval(timer)
  const start = progress.value
  const t0 = Date.now()
  timer = setInterval(() => {
    const ratio = Math.min(1, (Date.now() - t0) / 760)
    progress.value = start + (target - start) * ratio
    if (ratio >= 1) {
      clearInterval(timer)
      timer = null
    }
  }, 16)
}

function confirmCheckIn() {
  if (submitting.value) return
  submitting.value = true
  uni.showLoading({ title: '打卡中', mask: true })
  checkIn()
    .then((res) => {
      setTimeout(() => {
        uni.hideLoading()
        submitting.value = false
        showConfirm.value = false
        today.value = Object.assign({}, today.value, {
          signInDone: true,
          signInTime: today.value.signInTime || res.time,
          signOutDone: true,
          signOutTime: res.time
        })
        animateTo(100)
        uni.showToast({ title: '打卡成功', icon: 'success' })
      }, 1000)
    })
    .catch(() => {
      // 错误提示由请求层统一 toast，这里兜底关闭 loading，避免遮罩卡死
      uni.hideLoading()
      submitting.value = false
    })
}

function goReport() {
  uni.navigateTo({ url: '/pages/report/index' })
}

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <view class="page page--tab">
    <!-- 顶部渐变头图 -->
    <view class="hero" :style="{ paddingTop: statusBar + 'px' }">
      <view class="hero__gate">
        <view class="hero__gate-roof" />
        <view class="hero__gate-cols">
          <view class="hero__col" />
          <view class="hero__col" />
          <view class="hero__col" />
          <view class="hero__col" />
          <view class="hero__col" />
        </view>
        <view class="hero__gate-base" />
        <view class="hero__line" />
        <view class="hero__line hero__line--2" />
      </view>
      <view class="hero__content">
        <text class="hero__title">今日考勤</text>
        <text class="hero__sub">智能提醒：今日 {{ today.deadline }} 前完成签到</text>
      </view>
    </view>

    <!-- 上浮两张状态卡 -->
    <view class="wrap quick">
      <view class="quick__item card press">
        <view class="quick__icon">
          <AppIcon name="check-circle" :size="38" color="#FFFFFF" :stroke="2" />
        </view>
        <view class="quick__text">
          <text class="quick__title">今日签到</text>
          <text class="quick__sub">{{ signInText }}</text>
        </view>
      </view>
      <view class="quick__item card press">
        <view class="quick__icon quick__icon--blue">
          <AppIcon name="clock" :size="38" color="#FFFFFF" :stroke="2" />
        </view>
        <view class="quick__text">
          <text class="quick__title">今日签退</text>
          <text class="quick__sub" :class="{ 'is-warn': !today.signOutDone }">{{ signOutText }}</text>
        </view>
      </view>
    </view>

    <!-- 打卡卡 -->
    <view class="wrap">
      <view class="card punch">
        <view class="punch__ring">
          <image class="punch__ring-img" :src="ringSrc" mode="widthFix" />
          <view class="punch__center">
            <text class="punch__center-title">一键打卡</text>
            <text class="punch__center-sub">点击完成今日考勤</text>
          </view>
        </view>
        <view
          class="btn punch__btn press"
          :class="finished ? 'btn--disabled' : 'btn--primary'"
          @tap="openConfirm"
        >
          {{ finished ? '今日已打卡' : '一键打卡' }}
        </view>
        <view class="punch__face press" @tap="goFace">
          <AppIcon name="face" :size="28" color="#E4584F" />
          <text class="punch__face-text flex1">使用人脸识别打卡 / 首次录入</text>
          <AppIcon name="chevron-right" :size="26" color="#C9D3CD" />
        </view>
      </view>

      <!-- 智能提醒 -->
      <view class="card tips">
        <view class="tips__head">
          <text class="sec__title">智能提醒</text>
          <text class="sec__more" @tap="goReport">查看全部</text>
        </view>
        <view
          v-for="(item, index) in reminders"
          :key="item.id"
          class="tips__row"
          :class="{ 'is-last': index === reminders.length - 1 }"
          @tap="goReport"
        >
          <view class="tips__icon" :style="{ background: item.color + '1A' }">
            <AppIcon :name="item.icon" :size="34" :color="item.color" />
          </view>
          <view class="tips__body">
            <text class="tips__title ell">{{ item.title }}</text>
            <text class="tips__desc ell">{{ item.desc }}</text>
          </view>
          <view class="tips__right">
            <text class="tips__time">{{ item.time }}</text>
            <AppIcon name="chevron-right" :size="26" color="#B4BCC8" />
          </view>
        </view>
      </view>
    </view>

    <TabBar active="index" />

    <!-- 打卡确认弹窗 -->
    <Popup v-model:show="showConfirm" title="确认打卡">
      <view class="confirm">
        <view class="confirm__row">
          <view class="confirm__label">
            <AppIcon name="clock" :size="32" color="#3AAC6E" />
            <text>打卡时间</text>
          </view>
          <text class="confirm__value">{{ today.signInTime || '07:52' }}</text>
        </view>
        <view class="confirm__row">
          <view class="confirm__label">
            <AppIcon name="location" :size="32" color="#3AAC6E" />
            <text>打卡地点</text>
          </view>
          <text class="confirm__value confirm__value--sm">{{ today.location }}</text>
        </view>
        <view class="confirm__row">
          <view class="confirm__label">
            <AppIcon name="wifi" :size="32" color="#3AAC6E" />
            <text>WiFi 校验</text>
          </view>
          <text class="confirm__value confirm__value--ok">已连接 {{ today.wifi }}</text>
        </view>
        <view class="confirm__tip">
          <AppIcon name="alert" :size="28" color="#F5A93C" />
          <text>请确认定位与校园网已开启，打卡后不可撤销</text>
        </view>
      </view>
      <template #foot>
        <view class="confirm__btns">
          <view class="btn btn--ghost confirm__btn press" @tap="showConfirm = false">取消</view>
          <view class="btn btn--primary confirm__btn press" @tap="confirmCheckIn">确认打卡</view>
        </view>
      </template>
    </Popup>
  </view>
</template>

<style lang="scss" scoped>
.hero {
  position: relative;
  height: 460rpx;
  background: $grad-green;
  border-radius: 0 0 40rpx 40rpx;
  overflow: hidden;
  box-sizing: border-box;
}

.hero__gate {
  position: absolute;
  right: 24rpx;
  bottom: 96rpx;
  width: 320rpx;
  height: 180rpx;
  opacity: 0.9;
}

.hero__gate-roof {
  position: absolute;
  left: 10rpx;
  right: 10rpx;
  top: 8rpx;
  height: 18rpx;
  border-radius: 6rpx;
  background-color: rgba(255, 255, 255, 0.22);
}

.hero__gate-cols {
  position: absolute;
  left: 0;
  right: 0;
  top: 30rpx;
  height: 110rpx;
  display: flex;
  justify-content: space-between;
}

.hero__col {
  width: 22rpx;
  height: 110rpx;
  border-radius: 4rpx;
  background-color: rgba(255, 255, 255, 0.16);

  &:nth-child(3) {
    width: 34rpx;
    height: 128rpx;
    margin-top: -18rpx;
    background-color: rgba(255, 255, 255, 0.24);
  }
}

.hero__gate-base {
  position: absolute;
  left: -10rpx;
  right: -10rpx;
  bottom: 22rpx;
  height: 16rpx;
  border-radius: 4rpx;
  background-color: rgba(255, 255, 255, 0.2);
}

.hero__line {
  position: absolute;
  left: 40rpx;
  right: 40rpx;
  bottom: 0;
  height: 6rpx;
  border-radius: 4rpx;
  background-color: rgba(255, 255, 255, 0.12);
}

.hero__line--2 {
  bottom: -14rpx;
  left: 90rpx;
  right: 90rpx;
  opacity: 0.7;
}

.hero__content {
  position: relative;
  padding: 40rpx 32rpx 0;
  display: flex;
  flex-direction: column;
}

.hero__title {
  font-size: 52rpx;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 2rpx;
}

.hero__sub {
  margin-top: 16rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.86);
}

.quick {
  position: relative;
  z-index: 2;
  margin-top: -96rpx;
  display: flex;
}

.quick__item {
  flex: 1;
  padding: 24rpx 20rpx;
  display: flex;
  align-items: center;
  min-width: 0;

  & + & {
    margin-left: $gap;
  }
}

.quick__icon {
  width: 68rpx;
  height: 68rpx;
  border-radius: 50%;
  background: $grad-green;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &--blue {
    background: $grad-blue;
  }
}

.quick__text {
  margin-left: 16rpx;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.quick__title {
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}

.quick__sub {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: $c-text-sub;

  &.is-warn {
    color: $c-orange;
  }
}

.punch {
  margin-top: $gap;
  padding: 40rpx 32rpx 32rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.punch__ring {
  position: relative;
  width: 400rpx;
  height: 400rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.punch__ring-img {
  width: 400rpx;
  height: 400rpx;
}

.punch__center {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.punch__center-title {
  font-size: 40rpx;
  font-weight: 700;
  color: $c-text;
}

.punch__center-sub {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.punch__btn {
  margin-top: 36rpx;
  width: 100%;
}

.punch__face {
  margin-top: 24rpx;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background-color: #f7faf8;
  display: flex;
  align-items: center;
}

.punch__face-text {
  margin-left: 14rpx;
  font-size: 26rpx;
  color: $c-text;
}

.tips {
  margin-top: $gap;
  padding: 28rpx;
}

.tips__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.tips__row {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
  border-bottom: 1px solid $c-line;

  &.is-last {
    border-bottom: none;
    padding-bottom: 4rpx;
  }
}

.tips__icon {
  width: 64rpx;
  height: 64rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.tips__body {
  flex: 1;
  min-width: 0;
  margin-left: 18rpx;
  display: flex;
  flex-direction: column;
}

.tips__title {
  font-size: 26rpx;
  color: $c-text;
}

.tips__desc {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.tips__right {
  display: flex;
  align-items: center;
  margin-left: 12rpx;
}

.tips__time {
  font-size: 22rpx;
  color: $c-text-placeholder;
  margin-right: 4rpx;
}

.confirm__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26rpx 0;
  border-bottom: 1px solid $c-line;
}

.confirm__label {
  display: flex;
  align-items: center;
  font-size: 28rpx;
  color: $c-text-sub;

  text {
    margin-left: 12rpx;
  }
}

.confirm__value {
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;

  &--sm {
    font-size: 24rpx;
    font-weight: 400;
    max-width: 420rpx;
    text-align: right;
  }

  &--ok {
    font-size: 26rpx;
    color: $c-primary;
  }
}

.confirm__tip {
  margin-top: 24rpx;
  padding: 20rpx;
  border-radius: 16rpx;
  background-color: #fff8ec;
  display: flex;
  align-items: center;
  font-size: 22rpx;
  color: #c98422;
  line-height: 1.5;

  text {
    margin-left: 10rpx;
  }
}

.confirm__btns {
  display: flex;
}

.confirm__btn {
  flex: 1;

  & + & {
    margin-left: $gap;
  }
}
</style>