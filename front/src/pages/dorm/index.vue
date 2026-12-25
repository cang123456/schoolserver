<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getActiveSession, getMyDorm } from '../../api/dorm'

/** 批次状态 → 页面中文 */
const STATUS_TEXT = {
  OPEN: '进行中',
  UPCOMING: '未开始',
  CLOSED: '已结束',
  NONE: '暂无开放批次',
  DISABLED: '暂无开放批次'
}
/** 批次状态 → 标签配色 */
const STATUS_CLASS = {
  OPEN: 'pill--green',
  UPCOMING: 'pill--blue',
  CLOSED: 'pill--gray',
  NONE: 'pill--gray',
  DISABLED: 'pill--gray'
}
/** 批次状态 → 引导文案 */
const STATUS_TIP = {
  OPEN: '选房进行中，快去挑选心仪的床位吧',
  UPCOMING: '选房尚未开始，请留意开放时间',
  CLOSED: '本批次选房已结束',
  NONE: '当前没有开放的选房批次，请等待学校通知',
  DISABLED: '当前没有开放的选房批次，请等待学校通知'
}

const loading = ref(true)
const session = ref({ sessionName: '', status: 'NONE', startTime: '', endTime: '' })
const errorText = ref('')
const mine = ref({ assigned: false })

const statusText = computed(() => STATUS_TEXT[session.value.status] || STATUS_TEXT.NONE)
const statusClass = computed(() => STATUS_CLASS[session.value.status] || 'pill--gray')
const statusTip = computed(() => STATUS_TIP[session.value.status] || STATUS_TIP.NONE)
const hasRange = computed(() => !!(session.value.startTime && session.value.endTime))
const mineRoomText = computed(() => {
  const m = mine.value
  if (!m.assigned) return ''
  return `${m.buildingName || '—'} · ${m.floorNo !== null && m.floorNo !== undefined ? `${m.floorNo} 层` : '—'} · ${m.roomNo || '—'} 房间 · ${m.bedNo || '—'} 号床`
})

onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  errorText.value = ''
  const [sessionRes, mineRes] = await Promise.all([
    getActiveSession({ silent: true }).catch((err) => {
      errorText.value = (err && err.message) || '批次信息加载失败'
      return null
    }),
    getMyDorm({ silent: true }).catch(() => null)
  ])
  if (sessionRes) {
    session.value = {
      sessionName: sessionRes.sessionName || '',
      status: sessionRes.status || 'NONE',
      startTime: sessionRes.startTime || '',
      endTime: sessionRes.endTime || ''
    }
  } else {
    session.value = { sessionName: '', status: 'NONE', startTime: '', endTime: '' }
  }
  mine.value = mineRes && mineRes.assigned ? mineRes : { assigned: false }
  loading.value = false
}

function goBuildings() {
  uni.navigateTo({ url: '/pages/dorm/buildings' })
}

function goMine() {
  uni.navigateTo({ url: '/pages/dorm/mine' })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="宿舍随心选" :show-right="false" />

    <view class="wrap">
      <view class="hero">
        <view class="hero__top">
          <text class="hero__label">当前选房批次</text>
          <view class="hero__status">{{ statusText }}</view>
        </view>
        <text class="hero__name ell">{{ session.sessionName || '暂无开放批次' }}</text>
        <view v-if="hasRange" class="hero__time">
          <AppIcon name="calendar" :size="26" color="#FFFFFF" />
          <text class="hero__range">{{ session.startTime }} 至 {{ session.endTime }}</text>
        </view>
        <text v-if="errorText" class="hero__tip">{{ errorText }}</text>
        <text v-else class="hero__tip">{{ statusTip }}</text>
      </view>

      <view class="actions">
        <view class="btn btn--primary press" @tap="goBuildings">
          <AppIcon name="home" :size="34" color="#FFFFFF" />
          <text class="actions__text">去选房</text>
        </view>
        <view class="btn btn--ghost press actions__mine" @tap="goMine">
          <AppIcon name="list" :size="34" color="#3AAC6E" />
          <text class="actions__text">我的宿舍</text>
        </view>
      </view>

      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">我的宿舍</text>
          <text class="sec__more" @tap="goMine">{{ mine.assigned ? '查看详情' : '前往查看' }}</text>
        </view>
        <view v-if="loading" class="card state">
          <text class="state__text">加载中…</text>
        </view>
        <view v-else-if="mine.assigned" class="card mine press" @tap="goMine">
          <view class="mine__icon">
            <AppIcon name="home" :size="36" color="#3AAC6E" />
          </view>
          <view class="mine__body">
            <view class="mine__title-row">
              <text class="mine__name ell">{{ mineRoomText }}</text>
              <view class="pill pill--green">已分配</view>
            </view>
            <text class="mine__meta ell">{{ mine.sessionName || '选房批次' }} · {{ mine.assignedTime || '—' }}</text>
          </view>
          <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
        </view>
        <view v-else class="card state" @tap="goMine">
          <AppIcon name="seat" :size="40" color="#C9D3CD" />
          <text class="state__text">尚未选房，选房后可在此查看床位信息</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.hero {
  margin-top: 12rpx;
  padding: 36rpx 34rpx 34rpx;
  border-radius: $radius-lg;
  background: $grad-green;
  box-shadow: $shadow-btn;
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero__label {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.86);
}

.hero__status {
  height: 44rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  font-size: 22rpx;
  color: #ffffff;
}

.hero__name {
  display: block;
  margin-top: 20rpx;
  font-size: 42rpx;
  font-weight: 700;
  color: #ffffff;
}

.hero__time {
  display: flex;
  align-items: center;
  margin-top: 22rpx;
}

.hero__range {
  margin-left: 10rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.92);
}

.hero__tip {
  display: block;
  margin-top: 18rpx;
  font-size: 23rpx;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.86);
}

.actions {
  display: flex;
  margin-top: 32rpx;
}

.actions__text {
  margin-left: 12rpx;
}

.actions__mine {
  margin-left: $gap;
}

.btn {
  flex: 1;
}

.mine {
  display: flex;
  align-items: center;
  padding: 26rpx;
}

.mine__icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mine__body {
  flex: 1;
  min-width: 0;
  margin: 0 16rpx 0 20rpx;
}

.mine__title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.mine__name {
  flex: 1;
  min-width: 0;
  margin-right: 12rpx;
  font-size: 29rpx;
  font-weight: 600;
  color: $c-text;
}

.mine__meta {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.state {
  display: flex;
  align-items: center;
  padding: 30rpx 26rpx;
}

.state__text {
  margin-left: 16rpx;
  font-size: 25rpx;
  color: $c-text-sub;
}

.state .state__text:first-child {
  margin-left: 0;
}
</style>
