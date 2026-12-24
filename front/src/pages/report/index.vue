<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getReportRecords } from '../../api/index'

const tabs = ['全部', '迟到', '早退', '缺勤', '请假']
const activeTab = ref('全部')
const start = ref('2026-12-15')
const end = ref('2026-12-21')
const list = ref([])
const loading = ref(false)

const statusClass = {
  迟到: 'pill--orange',
  早退: 'pill--orange',
  缺勤: 'pill--red',
  请假: 'pill--blue'
}

const todayAbnormal = computed(() => list.value.filter((i) => i.date === '2026-12-18').length)

onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  list.value = await getReportRecords({
    type: activeTab.value,
    start: start.value,
    end: end.value
  })
  loading.value = false
}

function changeTab(tab) {
  if (activeTab.value === tab) return
  activeTab.value = tab
  loadData()
}

function onStartChange(e) {
  start.value = e.detail.value
  if (start.value > end.value) end.value = start.value
  loadData()
}

function onEndChange(e) {
  end.value = e.detail.value
  if (end.value < start.value) start.value = end.value
  loadData()
}

function resetFilter() {
  start.value = '2026-12-15'
  end.value = '2026-12-21'
  activeTab.value = '全部'
  loadData()
}

function onRight() {
  uni.showToast({ title: '已按时间倒序排列', icon: 'none' })
}

function goDetail() {
  uni.navigateTo({ url: '/pages/detail/index' })
}
</script>

<template>
  <view class="page page--tab">
    <NavBar title="考勤报表" @right="onRight" />

    <view class="wrap">
      <scroll-view class="tabs" scroll-x :show-scrollbar="false">
        <view class="tabs__inner">
          <view
            v-for="tab in tabs"
            :key="tab"
            class="tabs__item"
            :class="{ 'is-active': tab === activeTab }"
            @tap="changeTab(tab)"
          >
            {{ tab }}
          </view>
        </view>
      </scroll-view>

      <view class="card filter">
        <view class="filter__head">
          <text class="sec__title">筛选记录</text>
          <text class="filter__reset" @tap="resetFilter">重置</text>
        </view>
        <view class="filter__row">
          <picker mode="date" :value="start" @change="onStartChange">
            <view class="filter__date">
              <AppIcon name="calendar" :size="30" color="#3AAC6E" />
              <text class="filter__date-text">{{ start }}</text>
            </view>
          </picker>
          <text class="filter__sep">至</text>
          <picker mode="date" :value="end" @change="onEndChange">
            <view class="filter__date">
              <AppIcon name="calendar" :size="30" color="#3AAC6E" />
              <text class="filter__date-text">{{ end }}</text>
            </view>
          </picker>
        </view>
      </view>

      <view class="cards">
        <view class="cards__item card press" @tap="goDetail">
          <view class="cards__icon cards__icon--orange">
            <AppIcon name="clock" :size="34" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="cards__label">今日异常</text>
          <text class="cards__num">{{ todayAbnormal }}</text>
        </view>
        <view class="cards__item cards__item--blue press" @tap="goDetail">
          <view class="cards__icon cards__icon--white">
            <AppIcon name="alert" :size="34" color="#3981ED" :stroke="2" />
          </view>
          <text class="cards__label cards__label--white">异常记录</text>
          <text class="cards__num cards__num--white">{{ list.length }}</text>
        </view>
      </view>

      <view class="list card">
        <view class="list__head">
          <text class="sec__title">异常明细</text>
          <text class="sec__more">共 {{ list.length }} 条</text>
        </view>
        <view
          v-for="(item, index) in list"
          :key="item.id"
          class="list__row"
          :class="{ 'is-last': index === list.length - 1 }"
        >
          <view class="list__index">{{ index + 1 }}</view>
          <view class="list__body">
            <view class="list__line">
              <text class="list__name">{{ item.name }}</text>
              <view class="pill" :class="statusClass[item.status]">{{ item.status }}</view>
            </view>
            <text class="list__meta ell">{{ item.className }} · {{ item.course }}</text>
          </view>
          <view class="list__right">
            <text class="list__time">{{ item.time }}</text>
            <text class="list__date">{{ item.date }}</text>
          </view>
        </view>
        <EmptyState v-if="!loading && !list.length" text="该筛选条件下暂无异常记录" icon="check-circle" />
      </view>
    </view>

    <TabBar active="statistics" />
  </view>
</template>

<style lang="scss" scoped>
.tabs {
  margin-top: 8rpx;
  white-space: nowrap;
  width: 100%;
}

.tabs__inner {
  display: inline-flex;
  align-items: center;
}

.tabs__item {
  height: 60rpx;
  padding: 0 28rpx;
  margin-right: 16rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  font-size: 26rpx;
  color: $c-text-sub;
  display: inline-flex;
  align-items: center;
  transition: all 0.18s ease;

  &.is-active {
    background: $grad-green;
    color: #ffffff;
    font-weight: 600;
    box-shadow: 0 8rpx 18rpx rgba(58, 172, 110, 0.24);
  }
}

.filter {
  margin-top: $gap;
  padding: 26rpx 28rpx;
}

.filter__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.filter__reset {
  font-size: 24rpx;
  color: $c-primary;
}

.filter__row {
  margin-top: 22rpx;
  display: flex;
  align-items: center;
}

.filter__date {
  height: 72rpx;
  padding: 0 20rpx;
  border-radius: 16rpx;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
}

.filter__date-text {
  margin-left: 10rpx;
  font-size: 24rpx;
  color: $c-primary-dark;
}

.filter__sep {
  margin: 0 16rpx;
  font-size: 24rpx;
  color: $c-text-placeholder;
}

.cards {
  display: flex;
  margin-top: $gap;
}

.cards__item {
  flex: 1;
  padding: 26rpx 24rpx;
  display: flex;
  flex-direction: column;

  & + & {
    margin-left: $gap;
  }

  &--blue {
    background: $grad-blue;
    border-radius: $radius;
    box-shadow: 0 8rpx 24rpx rgba(57, 129, 237, 0.22);
  }
}

.cards__icon {
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;

  &--orange {
    background: $grad-orange;
  }

  &--white {
    background-color: rgba(255, 255, 255, 0.92);
  }
}

.cards__label {
  margin-top: 16rpx;
  font-size: 24rpx;
  color: $c-text-sub;

  &--white {
    color: rgba(255, 255, 255, 0.86);
  }
}

.cards__num {
  margin-top: 6rpx;
  font-size: 42rpx;
  font-weight: 700;
  color: $c-text;

  &--white {
    color: #ffffff;
  }
}

.list {
  margin-top: $gap;
  padding: 26rpx 28rpx 8rpx;
}

.list__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6rpx;
}

.list__row {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
  border-bottom: 1px solid $c-line;

  &.is-last {
    border-bottom: none;
  }
}

.list__index {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  color: $c-primary-dark;
  font-size: 24rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.list__body {
  flex: 1;
  min-width: 0;
  margin-left: 18rpx;
}

.list__line {
  display: flex;
  align-items: center;
}

.list__name {
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
  margin-right: 12rpx;
}

.list__meta {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.list__right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  margin-left: 12rpx;
}

.list__time {
  font-size: 26rpx;
  font-weight: 600;
  color: $c-text;
}

.list__date {
  margin-top: 6rpx;
  font-size: 20rpx;
  color: $c-text-placeholder;
}
</style>