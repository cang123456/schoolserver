<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import { getWarnings } from '../../api/index'

const info = ref({
  semester: '',
  termCount: 0,
  total: 0,
  list: [],
  trend: { categories: [], series: [] }
})

const legend = computed(() => info.value.trend.series || [])

onShow(() => {
  loadData()
})

async function loadData() {
  info.value = await getWarnings()
}

function onRight() {
  uni.showToast({ title: '预警规则：绩点<3.0 或 缺勤≥1 次', icon: 'none' })
}

function goWarningList() {
  uni.navigateTo({ url: '/pages/detail/index' })
}
</script>

<template>
  <view class="page page--tab">
    <NavBar title="学业预警" @right="onRight" />

    <view class="wrap">
      <view class="stat-row">
        <view class="stat-row__item card press" @tap="goWarningList">
          <view class="stat-row__icon stat-row__icon--green">
            <AppIcon name="calendar" :size="34" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="stat-row__label">本学期</text>
          <text class="stat-row__num">{{ info.termCount }}</text>
          <text class="stat-row__desc">{{ info.semester }}</text>
        </view>
        <view class="stat-row__item card press" @tap="goWarningList">
          <view class="stat-row__icon stat-row__icon--orange">
            <AppIcon name="alert" :size="34" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="stat-row__label">预警总数</text>
          <text class="stat-row__num stat-row__num--orange">{{ info.total }}</text>
          <text class="stat-row__desc">含历史累计记录</text>
        </view>
      </view>

      <view class="card chart">
        <view class="chart__head">
          <text class="sec__title">学业成绩趋势</text>
          <view class="pill pill--blue">近 4 个月</view>
        </view>
        <view class="chart__legend">
          <view v-for="item in legend" :key="item.name" class="legend-item">
            <view class="legend-item__dot" :style="{ background: item.color }" />
            <text class="legend-item__text">{{ item.name }}</text>
          </view>
        </view>
        <LineChart
          :series="info.trend.series"
          :categories="info.trend.categories"
          :height="330"
        />
      </view>

      <view class="card warns">
        <view class="warns__head">
          <text class="sec__title">预警记录</text>
          <text class="sec__more">共 {{ info.list.length }} 条</text>
        </view>
        <view
          v-for="(item, index) in info.list"
          :key="item.id"
          class="warns__row"
          :class="{ 'is-last': index === info.list.length - 1 }"
        >
          <view class="warns__dot" />
          <view class="warns__body">
            <text class="warns__title ell">{{ item.title }}</text>
            <text class="warns__time">{{ item.time }}</text>
          </view>
          <view class="pill" :class="item.level === '中度' ? 'pill--orange' : 'pill--blue'">
            {{ item.level }}
          </view>
        </view>
      </view>
    </view>

    <TabBar active="message" />
  </view>
</template>

<style lang="scss" scoped>
.stat-row {
  display: flex;
  margin-top: 8rpx;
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

  &--green {
    background: $grad-green;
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

.stat-row__num {
  margin-top: 8rpx;
  font-size: 48rpx;
  font-weight: 700;
  color: $c-text;

  &--orange {
    color: $c-orange;
  }
}

.stat-row__desc {
  margin-top: 6rpx;
  font-size: 20rpx;
  color: $c-text-placeholder;
}

.chart {
  margin-top: $gap;
  padding: 28rpx 24rpx 20rpx;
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

.warns {
  margin-top: $gap;
  padding: 26rpx 28rpx 10rpx;
}

.warns__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.warns__row {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
  border-bottom: 1px solid $c-line;

  &.is-last {
    border-bottom: none;
  }
}

.warns__dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background-color: $c-orange;
  flex-shrink: 0;
}

.warns__body {
  flex: 1;
  min-width: 0;
  margin: 0 16rpx;
  display: flex;
  flex-direction: column;
}

.warns__title {
  font-size: 26rpx;
  color: $c-text;
}

.warns__time {
  margin-top: 8rpx;
  font-size: 20rpx;
  color: $c-text-placeholder;
}
</style>