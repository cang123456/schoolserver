<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import { getDetailStats } from '../../api/index'

const stats = ref({
  month: '',
  rate: 0,
  abnormal: 0,
  normalDays: 0,
  abnormalDays: 0,
  analysis: { categories: [], series: [] }
})

onShow(() => {
  loadData()
})

async function loadData() {
  stats.value = await getDetailStats()
}

const legend = computed(() => stats.value.analysis.series || [])

function onRight() {
  uni.showToast({ title: '统计口径：按周汇总课次', icon: 'none' })
}
</script>

<template>
  <view class="page page--tab">
    <NavBar title="数据统计" @right="onRight" />

    <view class="wrap">
      <view class="sum-row">
        <view class="sum sum--green press">
          <view class="sum__head">
            <text class="sum__label">本月出勤率</text>
            <AppIcon name="trend" :size="32" color="#FFFFFF" />
          </view>
          <view class="sum__value">
            <text class="sum__num">{{ stats.rate }}</text>
            <text class="sum__unit">%</text>
          </view>
          <view class="sum__bar">
            <view class="sum__bar-fill" :style="{ width: stats.rate + '%' }" />
          </view>
          <text class="sum__foot">正常出勤 {{ stats.normalDays }} 天</text>
        </view>

        <view class="sum sum--blue press">
          <view class="sum__head">
            <text class="sum__label">异常次数</text>
            <AppIcon name="alert" :size="32" color="#FFFFFF" />
          </view>
          <view class="sum__value">
            <text class="sum__num">{{ stats.abnormal }}</text>
            <text class="sum__unit">次</text>
          </view>
          <view class="sum__bar">
            <view class="sum__bar-fill" :style="{ width: stats.abnormal * 8 + '%' }" />
          </view>
          <text class="sum__foot">异常考勤 {{ stats.abnormalDays }} 天</text>
        </view>
      </view>

      <view class="card analysis">
        <view class="analysis__head">
          <text class="sec__title">考勤明细分析</text>
          <view class="pill pill--green">{{ stats.month }}</view>
        </view>
        <view class="analysis__legend">
          <view v-for="item in legend" :key="item.name" class="legend-item">
            <view class="legend-item__dot" :style="{ background: item.color }" />
            <text class="legend-item__text">{{ item.name }}</text>
          </view>
        </view>
        <LineChart
          :series="stats.analysis.series"
          :categories="stats.analysis.categories"
          :height="330"
        />
        <view class="analysis__foot">
          <view class="data-item">
            <text class="data-item__num">{{ stats.normalDays }}</text>
            <text class="data-item__label">正常出勤</text>
          </view>
          <view class="data-item">
            <text class="data-item__num data-item__num--orange">2</text>
            <text class="data-item__label">迟到</text>
          </view>
          <view class="data-item">
            <text class="data-item__num data-item__num--orange">1</text>
            <text class="data-item__label">早退</text>
          </view>
          <view class="data-item">
            <text class="data-item__num data-item__num--red">1</text>
            <text class="data-item__label">缺勤</text>
          </view>
        </view>
      </view>
    </view>

    <TabBar active="statistics" />
  </view>
</template>

<style lang="scss" scoped>
.sum-row {
  display: flex;
  margin-top: 8rpx;
}

.sum {
  flex: 1;
  min-width: 0;
  padding: 26rpx 24rpx 24rpx;
  border-radius: $radius-lg;
  color: #ffffff;
  overflow: hidden;

  & + & {
    margin-left: $gap;
  }

  &--green {
    background: $grad-green;
    box-shadow: 0 12rpx 28rpx rgba(58, 172, 110, 0.24);
  }

  &--blue {
    background: $grad-blue;
    box-shadow: 0 12rpx 28rpx rgba(57, 129, 237, 0.24);
  }
}

.sum__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sum__label {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.9);
}

.sum__value {
  margin-top: 18rpx;
  display: flex;
  align-items: baseline;
}

.sum__num {
  font-size: 52rpx;
  font-weight: 700;
  line-height: 1;
}

.sum__unit {
  margin-left: 4rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.9);
}

.sum__bar {
  margin-top: 20rpx;
  height: 10rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.28);
  overflow: hidden;
}

.sum__bar-fill {
  height: 100%;
  border-radius: 999rpx;
  background-color: #ffffff;
  transition: width 0.5s ease;
}

.sum__foot {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.86);
}

.analysis {
  margin-top: $gap;
  padding: 28rpx 24rpx 20rpx;
}

.analysis__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.analysis__legend {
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

.analysis__foot {
  display: flex;
  border-top: 1px solid $c-line;
  padding-top: 22rpx;
  margin-top: 10rpx;
}

.data-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.data-item__num {
  font-size: 32rpx;
  font-weight: 700;
  color: $c-primary;

  &--orange {
    color: $c-orange;
  }

  &--red {
    color: $c-red;
  }
}

.data-item__label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}
</style>