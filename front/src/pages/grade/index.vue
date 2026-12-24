<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import Popup from '../../components/Popup.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getGrades } from '../../api/index'

const keyword = ref('')
const activeType = ref('全部')
const types = ['全部', '必修', '选修']
const grades = ref([])
const showDetail = ref(false)
const current = ref(null)

const list = computed(() =>
  grades.value.filter((item) => {
    const matchType = activeType.value === '全部' || item.type === activeType.value
    const matchKey = !keyword.value || item.name.indexOf(keyword.value) > -1
    return matchType && matchKey
  })
)

const avgScore = computed(() => {
  if (!list.value.length) return 0
  const total = list.value.reduce((sum, item) => sum + item.score, 0)
  return (total / list.value.length).toFixed(1)
})

onShow(() => {
  loadData()
})

async function loadData() {
  grades.value = await getGrades()
}

function openDetail(item) {
  current.value = item
  showDetail.value = true
}

function barWidth(value) {
  return `${Math.min(100, value)}%`
}

function onRight() {
  uni.showToast({ title: '成绩数据更新于 2026-12-20', icon: 'none' })
}
</script>

<template>
  <view class="page page--tab">
    <NavBar title="成绩查询" @right="onRight" />

    <view class="wrap">
      <view class="search">
        <AppIcon name="search" :size="32" color="#B4BCC8" />
        <input
          v-model="keyword"
          class="search__input"
          type="text"
          placeholder="搜索课程名称"
          placeholder-class="search__ph"
          confirm-type="search"
        />
        <view v-if="keyword" class="search__clear" @tap="keyword = ''">
          <AppIcon name="close" :size="28" color="#B4BCC8" />
        </view>
      </view>

      <view class="filters">
        <view
          v-for="type in types"
          :key="type"
          class="filters__item"
          :class="{ 'is-active': type === activeType }"
          @tap="activeType = type"
        >
          {{ type }}
        </view>
      </view>

      <view class="summary">
        <text class="summary__text">共 {{ list.length }} 门课程</text>
        <text class="summary__avg">平均分 {{ avgScore }}</text>
      </view>

      <view class="list card">
        <view
          v-for="(item, index) in list"
          :key="item.id"
          class="list__row"
          :class="{ 'is-last': index === list.length - 1 }"
          @tap="openDetail(item)"
        >
          <view class="list__icon">
            <AppIcon name="book" :size="34" color="#3AAC6E" />
          </view>
          <view class="list__body">
            <text class="list__name ell">{{ item.name }}</text>
            <text class="list__meta">{{ item.credit }} 学分 · {{ item.type }} · {{ item.teacher }}</text>
          </view>
          <view class="list__right">
            <text class="list__score">{{ item.score }}</text>
            <view class="pill pill--green">{{ item.level }}</view>
          </view>
        </view>
        <EmptyState v-if="!list.length" text="没有找到相关课程" icon="search" />
      </view>
    </view>

    <TabBar active="statistics" />

    <Popup v-model:show="showDetail" :title="current ? current.name : '成绩构成'">
      <view v-if="current" class="detail">
        <view class="detail__head">
          <view class="detail__left">
            <text class="detail__course">{{ current.name }}</text>
            <text class="detail__meta">{{ current.credit }} 学分 · {{ current.type }} · {{ current.teacher }}</text>
          </view>
          <view class="detail__score">
            <text class="detail__num">{{ current.score }}</text>
            <view class="pill pill--green">{{ current.level }}</view>
          </view>
        </view>
        <view class="detail__item">
          <view class="detail__line">
            <text>平时成绩</text>
            <text class="detail__value">{{ current.detail.usual }}</text>
          </view>
          <view class="bar">
            <view class="bar__fill bar__fill--green" :style="{ width: barWidth(current.detail.usual) }" />
          </view>
        </view>
        <view class="detail__item">
          <view class="detail__line">
            <text>期中成绩</text>
            <text class="detail__value">{{ current.detail.mid }}</text>
          </view>
          <view class="bar">
            <view class="bar__fill bar__fill--blue" :style="{ width: barWidth(current.detail.mid) }" />
          </view>
        </view>
        <view class="detail__item">
          <view class="detail__line">
            <text>期末成绩</text>
            <text class="detail__value">{{ current.detail.final }}</text>
          </view>
          <view class="bar">
            <view class="bar__fill bar__fill--orange" :style="{ width: barWidth(current.detail.final) }" />
          </view>
        </view>
      </view>
      <template #foot>
        <view class="btn btn--primary press" @tap="showDetail = false">关闭</view>
      </template>
    </Popup>
  </view>
</template>

<style lang="scss" scoped>
.search {
  margin-top: 8rpx;
  height: 84rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  box-shadow: $shadow-card;
  display: flex;
  align-items: center;
  padding: 0 26rpx;
}

.search__input {
  flex: 1;
  margin-left: 14rpx;
  font-size: 26rpx;
  color: $c-text;
  height: 84rpx;
  line-height: 84rpx;
}

.search__ph {
  color: $c-text-placeholder;
  font-size: 26rpx;
}

.search__clear {
  width: 44rpx;
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.filters {
  display: flex;
  margin-top: $gap;
}

.filters__item {
  height: 60rpx;
  padding: 0 32rpx;
  margin-right: 16rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  font-size: 26rpx;
  color: $c-text-sub;
  display: flex;
  align-items: center;

  &.is-active {
    background: $grad-green;
    color: #ffffff;
    font-weight: 600;
    box-shadow: 0 8rpx 18rpx rgba(58, 172, 110, 0.24);
  }
}

.summary {
  margin-top: $gap;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.summary__text {
  font-size: 24rpx;
  color: $c-text-sub;
}

.summary__avg {
  font-size: 24rpx;
  color: $c-primary-dark;
  font-weight: 600;
}

.list {
  margin-top: 16rpx;
  padding: 8rpx 28rpx;
}

.list__row {
  display: flex;
  align-items: center;
  padding: 26rpx 0;
  border-bottom: 1px solid $c-line;

  &.is-last {
    border-bottom: none;
  }
}

.list__icon {
  width: 68rpx;
  height: 68rpx;
  border-radius: 20rpx;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.list__body {
  flex: 1;
  min-width: 0;
  margin-left: 18rpx;
  display: flex;
  flex-direction: column;
}

.list__name {
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}

.list__meta {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.list__right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  margin-left: 16rpx;
}

.list__score {
  font-size: 40rpx;
  font-weight: 700;
  color: $c-primary;
  line-height: 1;
}

.list__right .pill {
  margin-top: 10rpx;
}

.detail__head {
  display: flex;
  align-items: center;
  padding: 12rpx 0 24rpx;
  border-bottom: 1px solid $c-line;
}

.detail__left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.detail__course {
  font-size: 32rpx;
  font-weight: 600;
  color: $c-text;
}

.detail__meta {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.detail__score {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.detail__num {
  font-size: 52rpx;
  font-weight: 700;
  color: $c-primary;
  line-height: 1;
}

.detail__score .pill {
  margin-top: 10rpx;
}

.detail__item {
  margin-top: 28rpx;
}

.detail__line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 26rpx;
  color: $c-text-sub;
}

.detail__value {
  font-size: 26rpx;
  font-weight: 600;
  color: $c-text;
}

.bar {
  margin-top: 14rpx;
  height: 14rpx;
  border-radius: 999rpx;
  background-color: #f2f6f3;
  overflow: hidden;
}

.bar__fill {
  height: 100%;
  border-radius: 999rpx;
  transition: width 0.4s ease;

  &--green {
    background: $grad-green;
  }

  &--blue {
    background: $grad-blue;
  }

  &--orange {
    background: $grad-orange;
  }
}
</style>