<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import { getAttendanceStatistics } from '../../api/index'

const stats = ref({
  rate: 0,
  abnormal: 0,
  late: 0,
  early: 0,
  leave: 0,
  trend: { categories: [], series: [] }
})

onShow(() => {
  loadData()
})

async function loadData() {
  stats.value = await getAttendanceStatistics()
}

const labels = computed(() => [
  `出勤率 ${stats.value.rate}%`,
  `迟到 ${stats.value.late} 次`,
  `早退 ${stats.value.early} 次`
])

const legend = computed(() => stats.value.trend.series || [])

function goDetail() {
  uni.navigateTo({ url: '/pages/detail/index' })
}

function goReport() {
  uni.navigateTo({ url: '/pages/report/index' })
}

function onRight() {
  uni.showToast({ title: '统计口径：按课程考勤记录', icon: 'none' })
}
</script>

<template>
  <view class="page page--tab">
    <NavBar title="考勤统计" @right="onRight" />

    <view class="wrap">
      <view class="banner">
        <view class="banner__left">
          <text class="banner__title">考勤统计</text>
          <view class="banner__tags">
            <view v-for="(item, index) in labels" :key="index" class="banner__tag">
              <text>{{ item }}</text>
            </view>
          </view>
        </view>
        <view class="banner__deco">
          <view class="cube cube--a" />
          <view class="cube cube--b" />
          <view class="cube cube--c" />
        </view>
      </view>

      <view class="stat-row">
        <view class="stat-row__item card press" @tap="goDetail">
          <view class="stat-row__icon stat-row__icon--blue">
            <AppIcon name="stats" :size="36" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="stat-row__label">本月出勤</text>
          <view class="stat-row__value">
            <text class="stat-row__num">{{ stats.rate }}</text>
            <text class="stat-row__unit">%</text>
          </view>
        </view>
        <view class="stat-row__item card press" @tap="goReport">
          <view class="stat-row__icon stat-row__icon--orange">
            <AppIcon name="alert" :size="36" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="stat-row__label">异常记录</text>
          <view class="stat-row__value">
            <text class="stat-row__num">{{ stats.abnormal }}</text>
            <text class="stat-row__unit">次</text>
          </view>
        </view>
      </view>

      <view class="card chart-card">
        <view class="chart-card__head">
          <text class="sec__title">考勤趋势</text>
          <view class="pill pill--green">本月</view>
        </view>
        <view class="chart-card__legend">
          <view v-for="item in legend" :key="item.name" class="legend-item">
            <view class="legend-item__dot" :style="{ background: item.color }" />
            <text class="legend-item__text">{{ item.name }}</text>
          </view>
        </view>
        <LineChart
          :series="stats.trend.series"
          :categories="stats.trend.categories"
          :min="0"
          :max="100"
          :height="320"
        />
        <view class="chart-card__foot">
          <view class="chart-card__foot-item">
            <text class="chart-card__foot-label">迟到</text>
            <text class="chart-card__foot-value">{{ stats.late }} 次</text>
          </view>
          <view class="chart-card__foot-item">
            <text class="chart-card__foot-label">早退</text>
            <text class="chart-card__foot-value">{{ stats.early }} 次</text>
          </view>
          <view class="chart-card__foot-item">
            <text class="chart-card__foot-label">请假</text>
            <text class="chart-card__foot-value">{{ stats.leave }} 次</text>
          </view>
        </view>
      </view>
    </view>

    <TabBar active="statistics" />
  </view>
</template>

<style lang="scss" scoped>
.banner {
  position: relative;
  margin-top: 8rpx;
  height: 268rpx;
  border-radius: $radius-lg;
  background: $grad-blue;
  padding: 36rpx 32rpx;
  overflow: hidden;
  display: flex;
  align-items: flex-start;
}

.banner__left {
  flex: 1;
  min-width: 0;
  z-index: 2;
}

.banner__title {
  font-size: 40rpx;
  font-weight: 700;
  color: #ffffff;
}

.banner__tags {
  margin-top: 20rpx;
}

.banner__tag {
  display: inline-flex;
  align-items: center;
  height: 40rpx;
  padding: 0 16rpx;
  margin: 0 12rpx 12rpx 0;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.18);
  font-size: 22rpx;
  color: #ffffff;
}

.banner__deco {
  position: relative;
  width: 200rpx;
  height: 200rpx;
}

.cube {
  position: absolute;
  border-radius: 12rpx;

  &--a {
    right: 6rpx;
    top: 14rpx;
    width: 96rpx;
    height: 96rpx;
    background-color: rgba(255, 255, 255, 0.22);
    transform: rotate(18deg) skew(-8deg, -8deg);
  }

  &--b {
    right: 78rpx;
    top: 78rpx;
    width: 72rpx;
    height: 72rpx;
    background-color: rgba(255, 255, 255, 0.15);
    transform: rotate(18deg) skew(-8deg, -8deg);
  }

  &--c {
    right: 20rpx;
    top: 112rpx;
    width: 54rpx;
    height: 54rpx;
    background-color: rgba(255, 255, 255, 0.28);
    transform: rotate(18deg) skew(-8deg, -8deg);
  }
}

.stat-row {
  display: flex;
  margin-top: $gap;
}

.stat-row__item {
  flex: 1;
  padding: 26rpx 24rpx;
  display: flex;
  flex-direction: column;

  & + & {
    margin-left: $gap;
  }
}

.stat-row__icon {
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;

  &--blue {
    background: $grad-blue;
  }

  &--orange {
    background: $grad-orange;
  }
}

.stat-row__label {
  margin-top: 18rpx;
  font-size: 24rpx;
  color: $c-text-sub;
}

.stat-row__value {
  margin-top: 8rpx;
  display: flex;
  align-items: baseline;
}

.stat-row__num {
  font-size: 44rpx;
  font-weight: 700;
  color: $c-text;
}

.stat-row__unit {
  margin-left: 4rpx;
  font-size: 24rpx;
  color: $c-text-sub;
}

.chart-card {
  margin-top: $gap;
  padding: 28rpx 24rpx 20rpx;
}

.chart-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.chart-card__legend {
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

.chart-card__foot {
  display: flex;
  border-top: 1px solid $c-line;
  padding-top: 20rpx;
  margin-top: 8rpx;
}

.chart-card__foot-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.chart-card__foot-label {
  font-size: 22rpx;
  color: $c-text-sub;
}

.chart-card__foot-value {
  margin-top: 8rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}
</style>