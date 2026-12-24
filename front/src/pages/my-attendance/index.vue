<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import LineChart from '../../components/LineChart.vue'
import Popup from '../../components/Popup.vue'
import { getMyAttendance, getMonthlySummary } from '../../api/index'

const weekIndex = ref(0)
const month = ref('2026年12月')
const week = ref({ label: '本周', range: '', categories: [], signIn: [], signOut: [] })
const selectedDay = ref(2)
const showSummary = ref(false)
const summary = ref({ normal: 0, late: 0, absent: 0, leave: 0, month: '2026年12月' })

const weekdays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

const days = computed(() => {
  const range = week.value.range || ''
  const startStr = range.split('~')[0].trim()
  const startDay = Number((startStr.split('-')[2] || '1').replace(/^0/, ''))
  return weekdays.map((label, index) => ({
    label,
    date: String(startDay + index)
  }))
})

const series = computed(() => [
  { name: '签到', color: '#3AAC6E', data: week.value.signIn || [] },
  { name: '签退', color: '#3981DB', data: week.value.signOut || [] }
])

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getMyAttendance(weekIndex.value)
  month.value = res.month
  week.value = res.week
  const sum = await getMonthlySummary()
  summary.value = sum
}

function prevWeek() {
  if (weekIndex.value >= 2) {
    uni.showToast({ title: '已是最早记录', icon: 'none' })
    return
  }
  weekIndex.value += 1
  selectedDay.value = 2
  loadData()
}

function nextWeek() {
  if (weekIndex.value <= 0) {
    uni.showToast({ title: '已是最新一周', icon: 'none' })
    return
  }
  weekIndex.value -= 1
  selectedDay.value = 2
  loadData()
}

function selectDay(index) {
  selectedDay.value = index
}

function onRight() {
  uni.showToast({ title: '数据来源：校园门禁与课堂考勤', icon: 'none' })
}
</script>

<template>
  <view class="page">
    <NavBar title="我的考勤" @right="onRight" />

    <view class="wrap">
      <view class="week">
        <view class="week__switch">
          <view class="week__arrow press" @tap="prevWeek">
            <AppIcon name="chevron-left" :size="30" color="#3AAC6E" :stroke="2.2" />
          </view>
          <text class="week__label">{{ week.label }}</text>
          <view class="week__arrow press" @tap="nextWeek">
            <AppIcon name="chevron-right" :size="30" color="#3AAC6E" :stroke="2.2" />
          </view>
        </view>
        <text class="week__month">{{ month }}</text>
      </view>

      <view class="calendar card">
        <view
          v-for="(day, index) in days"
          :key="day.label"
          class="calendar__item"
          @tap="selectDay(index)"
        >
          <text class="calendar__week" :class="{ 'is-active': index === selectedDay }">
            {{ day.label }}
          </text>
          <view class="calendar__date" :class="{ 'is-active': index === selectedDay }">
            <text class="calendar__num">{{ day.date }}</text>
          </view>
          <view v-if="index === selectedDay" class="calendar__dot" />
        </view>
      </view>

      <view class="card chart">
        <view class="chart__head">
          <text class="sec__title">打卡时间趋势</text>
          <view class="pill pill--green">本月正常</view>
        </view>
        <view class="chart__legend">
          <view class="legend-item">
            <view class="legend-dot" style="background: #3aac6e" />
            <text class="legend-text">签到</text>
          </view>
          <view class="legend-item">
            <view class="legend-dot" style="background: #3981db" />
            <text class="legend-text">签退</text>
          </view>
        </view>
        <LineChart :series="series" :categories="week.categories" :height="320" />
        <text class="chart__hint">纵轴为打卡时间（分钟），0 表示当日无课程安排</text>
      </view>
    </view>

    <view class="bottom">
      <view class="btn btn--deep press" @tap="showSummary = true">月度汇总</view>
    </view>

    <Popup v-model:show="showSummary" :title="summary.month + ' 汇总'">
      <view class="summary">
        <view class="summary__item">
          <text class="summary__num summary__num--green">{{ summary.normal }}</text>
          <text class="summary__label">正常</text>
        </view>
        <view class="summary__item">
          <text class="summary__num summary__num--orange">{{ summary.late }}</text>
          <text class="summary__label">迟到</text>
        </view>
        <view class="summary__item">
          <text class="summary__num summary__num--red">{{ summary.absent }}</text>
          <text class="summary__label">缺勤</text>
        </view>
        <view class="summary__item">
          <text class="summary__num summary__num--blue">{{ summary.leave }}</text>
          <text class="summary__label">请假</text>
        </view>
      </view>
      <view class="summary__tip">本月出勤率 {{ summary.rate }}%，继续保持</view>
      <template #foot>
        <view class="btn btn--primary press" @tap="showSummary = false">知道了</view>
      </template>
    </Popup>
  </view>
</template>

<style lang="scss" scoped>
.page {
  padding-bottom: 200rpx;
}

.week {
  margin-top: 8rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.week__switch {
  display: flex;
  align-items: center;
}

.week__arrow {
  width: 56rpx;
  height: 56rpx;
  border-radius: 50%;
  background-color: #ffffff;
  box-shadow: $shadow-card;
  display: flex;
  align-items: center;
  justify-content: center;
}

.week__label {
  margin: 0 18rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}

.week__month {
  font-size: 24rpx;
  color: $c-text-sub;
}

.calendar {
  margin-top: $gap;
  padding: 24rpx 16rpx;
  display: flex;
  align-items: center;
}

.calendar__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.calendar__week {
  font-size: 22rpx;
  color: $c-text-sub;

  &.is-active {
    color: $c-primary;
    font-weight: 600;
  }
}

.calendar__date {
  margin-top: 12rpx;
  width: 62rpx;
  height: 62rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;

  &.is-active {
    background: $grad-green;
    box-shadow: 0 8rpx 16rpx rgba(58, 172, 110, 0.26);
  }
}

.calendar__num {
  font-size: 26rpx;
  color: $c-text;

  .calendar__date.is-active & {
    color: #ffffff;
    font-weight: 600;
  }
}

.calendar__dot {
  margin-top: 8rpx;
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background-color: $c-primary;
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

.legend-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  margin-right: 8rpx;
}

.legend-text {
  font-size: 22rpx;
  color: $c-text-sub;
}

.chart__hint {
  display: block;
  margin-top: 12rpx;
  font-size: 20rpx;
  color: $c-text-placeholder;
  text-align: center;
}

.bottom {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20rpx 32rpx calc(24rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background-color: rgba(246, 251, 247, 0.96);
}

.summary {
  display: flex;
  padding: 20rpx 0 8rpx;
}

.summary__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.summary__num {
  font-size: 44rpx;
  font-weight: 700;

  &--green {
    color: $c-primary;
  }

  &--orange {
    color: $c-orange;
  }

  &--red {
    color: $c-red;
  }

  &--blue {
    color: $c-blue;
  }
}

.summary__label {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: $c-text-sub;
}

.summary__tip {
  margin-top: 20rpx;
  padding: 18rpx;
  border-radius: 16rpx;
  background-color: $c-primary-light;
  font-size: 22rpx;
  color: $c-primary-dark;
  text-align: center;
}
</style>