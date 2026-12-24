<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getFreeClassrooms } from '../../api/index'

const filters = ref([])
const list = ref([])
const building = ref('全部')
const period = ref('08:00-10:00')
const onlyFree = ref(false)

const buildings = ['全部', '教学楼A', '教学楼B', '实验楼C']
const periods = ['08:00-10:00', '10:00-12:00', '14:00-16:00', '16:00-18:00']

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getFreeClassrooms({
    building: building.value,
    period: period.value,
    capacity: '全部'
  })
  filters.value = res.filters
  list.value = res.list
}

const shown = computed(() => (onlyFree.value ? list.value.filter((i) => i.status === '可选') : list.value))

function onBuilding(e) {
  building.value = buildings[e.detail.value]
  loadData()
}

function onPeriod(e) {
  period.value = periods[e.detail.value]
  loadData()
}

function toggleFree() {
  onlyFree.value = !onlyFree.value
}

function book(item) {
  uni.showModal({
    title: '预约教室',
    content: `${item.building} ${item.room} · ${item.period}`,
    confirmText: '确认预约',
    confirmColor: '#3AAC6E',
    success: (res) => {
      if (res.confirm) uni.showToast({ title: '预约成功', icon: 'success' })
    }
  })
}

function onRight() {
  uni.showToast({ title: '数据来源：教务排课系统', icon: 'none' })
}

function onRefresh() {
  loadData()
  uni.showToast({ title: '已刷新', icon: 'none' })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="空余教室" right-icon="question" @right="onRight" />

    <view class="wrap">
      <view class="filter">
        <picker mode="selector" :range="buildings" @change="onBuilding">
          <view class="filter__pill press">
            <AppIcon name="school" :size="28" color="#3AAC6E" />
            <text class="filter__text">{{ building }}</text>
            <AppIcon name="chevron-down" :size="24" color="#8A94A6" />
          </view>
        </picker>
        <picker mode="selector" :range="periods" @change="onPeriod">
          <view class="filter__pill press">
            <AppIcon name="clock" :size="28" color="#3981ED" />
            <text class="filter__text">{{ period }}</text>
            <AppIcon name="chevron-down" :size="24" color="#8A94A6" />
          </view>
        </picker>
        <view class="filter__icon press" :class="{ 'is-on': onlyFree }" @tap="toggleFree">
          <AppIcon name="filter" :size="30" :color="onlyFree ? '#3AAC6E' : '#8A94A6'" />
        </view>
      </view>

      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">可用教室</text>
          <text class="sec__more">{{ shown.length }} 间 · {{ period }}</text>
        </view>

        <view v-for="item in shown" :key="item.id" class="card room press" @tap="book(item)">
          <view class="room__icon">
            <AppIcon name="seat" :size="38" color="#3AAC6E" />
          </view>
          <view class="room__body">
            <view class="room__title-row">
              <text class="room__name">{{ item.building }} {{ item.room }}</text>
              <text class="room__status">{{ item.status }}</text>
            </view>
            <text class="room__sub">{{ item.period }} · 可容纳 {{ item.capacity }} 人</text>
          </view>
          <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
        </view>

        <EmptyState v-if="!shown.length" text="该时段暂无空余教室" icon="school" />

        <view class="refresh press" @tap="onRefresh">
          <AppIcon name="trend" :size="28" color="#8A94A6" />
          <text class="refresh__text">刷新空余教室</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.filter {
  display: flex;
  align-items: center;
  padding-top: 8rpx;
}

.filter__pill {
  display: flex;
  align-items: center;
  height: 68rpx;
  padding: 0 20rpx;
  margin-right: 16rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  box-shadow: $shadow-card;
}

.filter__text {
  margin: 0 8rpx;
  font-size: 24rpx;
  color: $c-text;
}

.filter__icon {
  width: 68rpx;
  height: 68rpx;
  border-radius: 50%;
  background-color: #ffffff;
  box-shadow: $shadow-card;
  display: flex;
  align-items: center;
  justify-content: center;

  &.is-on {
    background-color: $c-primary-light;
  }
}

.room {
  display: flex;
  align-items: center;
  padding: 26rpx 24rpx;

  & + & {
    margin-top: 20rpx;
  }
}

.room__icon {
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.room__body {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}

.room__title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.room__name {
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
}

.room__status {
  font-size: 23rpx;
  color: $c-blue;
}

.room__sub {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.refresh {
  margin-top: 28rpx;
  height: 84rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  box-shadow: $shadow-card;
  display: flex;
  align-items: center;
  justify-content: center;
}

.refresh__text {
  margin-left: 10rpx;
  font-size: 25rpx;
  color: $c-text-sub;
}
</style>