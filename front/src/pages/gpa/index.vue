<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import { getGpa } from '../../api/index'

const data = ref({
  avgGpa: 0,
  credits: 0,
  rank: '',
  trend: { categories: [], series: [] }
})

onShow(() => {
  loadData()
})

async function loadData() {
  data.value = await getGpa()
}

const legend = computed(() => data.value.trend.series || [])

function onRight() {
  uni.showToast({ title: '绩点按学分加权计算', icon: 'none' })
}
</script>

<template>
  <view class="page page--tab page--grad">
    <NavBar title="绩点与成绩" @right="onRight" />

    <view class="wrap">
      <view class="sum-row">
        <view class="sum sum--blue press">
          <view class="sum__head">
            <text class="sum__label">平均绩点</text>
            <AppIcon name="award" :size="34" color="#FFFFFF" />
          </view>
          <view class="sum__value">
            <text class="sum__num">{{ data.avgGpa }}</text>
            <text class="sum__unit">/ 5.0</text>
          </view>
          <text class="sum__foot">{{ data.rank }}</text>
        </view>

        <view class="sum sum--orange press">
          <view class="sum__head">
            <text class="sum__label">已修学分</text>
            <AppIcon name="book" :size="34" color="#FFFFFF" />
          </view>
          <view class="sum__value">
            <text class="sum__num">{{ data.credits }}</text>
            <text class="sum__unit">学分</text>
          </view>
          <text class="sum__foot">本学期共 8 门课程</text>
        </view>
      </view>

      <view class="card chart">
        <view class="chart__head">
          <text class="sec__title">成绩趋势</text>
          <view class="pill pill--green">近四学期</view>
        </view>
        <view class="chart__legend">
          <view v-for="item in legend" :key="item.name" class="legend-item">
            <view class="legend-item__dot" :style="{ background: item.color }" />
            <text class="legend-item__text">{{ item.name }}</text>
          </view>
        </view>
        <LineChart
          :series="data.trend.series"
          :categories="data.trend.categories"
          :height="340"
        />
        <view class="chart__foot">
          <view class="chart__foot-item">
            <text class="chart__foot-label">最高单科</text>
            <text class="chart__foot-value">96 分</text>
          </view>
          <view class="chart__foot-item">
            <text class="chart__foot-label">最低单科</text>
            <text class="chart__foot-value">79 分</text>
          </view>
          <view class="chart__foot-item">
            <text class="chart__foot-label">专业排名</text>
            <text class="chart__foot-value">18%</text>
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
  padding: 26rpx 24rpx 26rpx;
  border-radius: $radius-lg;
  color: #ffffff;

  & + & {
    margin-left: $gap;
  }

  &--blue {
    background: $grad-blue;
    box-shadow: 0 12rpx 28rpx rgba(57, 129, 237, 0.24);
  }

  &--orange {
    background: $grad-orange;
    box-shadow: 0 12rpx 28rpx rgba(245, 169, 60, 0.26);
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
  margin-top: 20rpx;
  display: flex;
  align-items: baseline;
}

.sum__num {
  font-size: 54rpx;
  font-weight: 700;
  line-height: 1;
}

.sum__unit {
  margin-left: 6rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.88);
}

.sum__foot {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.86);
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

.chart__foot {
  display: flex;
  border-top: 1px solid $c-line;
  padding-top: 20rpx;
  margin-top: 8rpx;
}

.chart__foot-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.chart__foot-label {
  font-size: 22rpx;
  color: $c-text-sub;
}

.chart__foot-value {
  margin-top: 8rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}
</style>