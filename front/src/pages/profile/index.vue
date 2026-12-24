<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import { getProfileStats, logout } from '../../api/index'

const user = ref({ name: '', studentNo: '', className: '', college: '', avatarText: '农' })
const stats = ref({
  attendanceRate: 0,
  avgScore: 0,
  courseCount: 0,
  leaveCount: 0,
  trend: { categories: [], series: [] }
})

const menus = [
  { key: 'attendance', name: '我的考勤', icon: 'clock', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/my-attendance/index' },
  { key: 'leave', name: '我的请假', icon: 'doc', color: '#F5A93C', bg: '#FFF4E3', url: '/pages/leave/index' },
  { key: 'grade', name: '成绩查询', icon: 'award', color: '#3981ED', bg: '#EAF2FF', url: '/pages/grade/index' },
  { key: 'gpa', name: '绩点与成绩', icon: 'trend', color: '#7B6CF6', bg: '#F0EEFE', url: '/pages/gpa/index' },
  { key: 'face', name: '人脸打卡 / 录入', icon: 'face', color: '#E4584F', bg: '#FDEEED', url: '/pages/face/index' },
  { key: 'ai', name: 'AI 助手', icon: 'star', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/ai/index' }
]

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getProfileStats()
  user.value = res.user
  stats.value = res.stats
}

const legend = computed(() => stats.value.trend.series || [])

function go(item) {
  uni.navigateTo({ url: item.url })
}

function onRight() {
  uni.showToast({ title: '设置：通知 / 隐私 / 版本', icon: 'none' })
}

function onLogout() {
  uni.showModal({
    title: '退出登录',
    content: '确定要退出当前账号吗？',
    confirmColor: '#E4584F',
    success: (res) => {
      if (res.confirm) {
        logout().then(() => {
          uni.removeStorageSync('token')
          uni.showToast({ title: '已退出登录', icon: 'none' })
          uni.reLaunch({ url: '/pages/login/index' })
        })
      }
    }
  })
}
</script>

<template>
  <view class="page page--tab page--grad">
    <NavBar title="个人中心" :show-back="false" right-icon="settings" @right="onRight" />

    <view class="wrap">
      <view class="hero">
        <view class="hero__avatar">
          <text class="hero__avatar-text">{{ user.avatarText }}</text>
        </view>
        <view class="hero__body">
          <text class="hero__name">{{ user.name }}</text>
          <text class="hero__sub">{{ user.className }} · {{ user.studentNo }}</text>
          <text class="hero__sub">{{ user.college }}</text>
        </view>
        <view class="pill pill--green">{{ user.major }}</view>
      </view>

      <view class="stats">
        <view class="stats__item card press">
          <text class="stats__value">{{ stats.attendanceRate }}<text class="stats__unit">%</text></text>
          <text class="stats__label">本月出勤</text>
        </view>
        <view class="stats__item card press">
          <text class="stats__value">{{ stats.avgScore }}<text class="stats__unit">分</text></text>
          <text class="stats__label">平均成绩</text>
        </view>
        <view class="stats__item card press">
          <text class="stats__value">{{ stats.leaveCount }}<text class="stats__unit">次</text></text>
          <text class="stats__label">请假记录</text>
        </view>
      </view>

      <view class="card chart">
        <view class="chart__head">
          <text class="sec__title">数据趋势</text>
          <view class="pill pill--blue">近五个月</view>
        </view>
        <view class="chart__legend">
          <view v-for="item in legend" :key="item.name" class="legend-item">
            <view class="legend-item__dot" :style="{ background: item.color }" />
            <text class="legend-item__text">{{ item.name }}</text>
          </view>
        </view>
        <LineChart
          :series="stats.trend.series"
          :categories="stats.trend.categories"
          :height="320"
        />
      </view>

      <view class="card board">
        <view
          v-for="(item, index) in menus"
          :key="item.key"
          class="menu"
          :class="{ 'is-last': index === menus.length - 1 }"
          @tap="go(item)"
        >
          <view class="menu__icon" :style="{ background: item.bg }">
            <AppIcon :name="item.icon" :size="32" :color="item.color" />
          </view>
          <text class="menu__label flex1">{{ item.name }}</text>
          <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
        </view>
      </view>

      <view class="btn btn--ghost logout press" @tap="onLogout">退出登录</view>
    </view>

    <TabBar active="profile" />
  </view>
</template>

<style lang="scss" scoped>
.hero {
  display: flex;
  align-items: center;
  margin-top: 8rpx;
  padding: 30rpx 26rpx;
  border-radius: $radius-lg;
  background: $grad-green;
  box-shadow: 0 14rpx 30rpx rgba(58, 172, 110, 0.24);
}

.hero__avatar {
  width: 108rpx;
  height: 108rpx;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.24);
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero__avatar-text {
  font-size: 42rpx;
  font-weight: 700;
  color: #ffffff;
}

.hero__body {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
  display: flex;
  flex-direction: column;
}

.hero__name {
  font-size: 38rpx;
  font-weight: 700;
  color: #ffffff;
}

.hero__sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.86);
}

.hero .pill {
  background-color: rgba(255, 255, 255, 0.22);
  color: #ffffff;
}

.stats {
  display: flex;
  margin-top: $gap;
}

.stats__item {
  flex: 1;
  min-width: 0;
  padding: 24rpx 16rpx;
  display: flex;
  flex-direction: column;
  align-items: center;

  & + & {
    margin-left: 16rpx;
  }
}

.stats__value {
  font-size: 38rpx;
  font-weight: 700;
  color: $c-text;
}

.stats__unit {
  font-size: 22rpx;
  color: $c-text-sub;
}

.stats__label {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.chart {
  margin-top: $gap;
  padding: 28rpx 24rpx 22rpx;
}

.chart__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.chart__legend {
  display: flex;
  align-items: center;
  margin: 16rpx 0 8rpx 4rpx;
}

.legend-item {
  display: flex;
  align-items: center;
  margin-right: 24rpx;
}

.legend-item__dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  margin-right: 8rpx;
}

.legend-item__text {
  font-size: 22rpx;
  color: $c-text-sub;
}

.board {
  margin-top: $gap;
  padding: 4rpx 26rpx;
}

.menu {
  display: flex;
  align-items: center;
  height: 104rpx;

  & + & {
    border-top: 1px solid $c-line;
  }
}

.menu__icon {
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.menu__label {
  margin-left: 20rpx;
  font-size: 28rpx;
  color: $c-text;
}

.logout {
  margin-top: 32rpx;
  font-size: 28rpx;
  font-weight: 500;
}
</style>