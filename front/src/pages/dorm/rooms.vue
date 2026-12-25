<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getDormRooms } from '../../api/dorm'

const buildingId = ref('')
const buildingName = ref('')
const list = ref([])
const loading = ref(true)
const errorText = ref('')

function decodeParam(value) {
  if (!value) return ''
  try {
    return decodeURIComponent(value)
  } catch (e) {
    return value
  }
}

onLoad((options = {}) => {
  buildingId.value = options.buildingId || ''
  buildingName.value = decodeParam(options.buildingName || '')
})

onShow(() => {
  loadData()
})

async function loadData() {
  if (!buildingId.value) {
    loading.value = false
    errorText.value = '缺少楼栋参数'
    return
  }
  loading.value = true
  errorText.value = ''
  try {
    const data = await getDormRooms(buildingId.value, { silent: true })
    list.value = Array.isArray(data) ? data : []
  } catch (err) {
    list.value = []
    errorText.value = (err && err.message) || '房间列表加载失败'
    uni.showToast({ title: errorText.value, icon: 'none' })
  } finally {
    loading.value = false
  }
}

function floorText(floorNo) {
  return floorNo !== null && floorNo !== undefined && floorNo !== '' ? `${floorNo} 层` : '楼层未填写'
}

function goBeds(item) {
  const query = [
    `roomId=${item.id}`,
    `roomNo=${encodeURIComponent(item.roomNo || '')}`,
    `buildingName=${encodeURIComponent(buildingName.value || '')}`
  ].join('&')
  uni.navigateTo({ url: `/pages/dorm/beds?${query}` })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar :title="buildingName || '选择房间'" :show-right="false" />

    <view class="wrap">
      <view class="head">
        <text class="head__title">{{ buildingName || '房间列表' }}</text>
        <text class="head__sub">共 {{ list.length }} 间可选，点击进入床位选择</text>
      </view>

      <view v-if="loading" class="card state">
        <text class="state__text">加载中…</text>
      </view>

      <view v-else-if="list.length" class="list">
        <view v-for="item in list" :key="item.id" class="card room press" @tap="goBeds(item)">
          <view class="room__icon">
            <AppIcon name="grid" :size="34" color="#3AAC6E" />
          </view>
          <view class="room__body">
            <view class="room__title-row">
              <text class="room__no">{{ item.roomNo }}</text>
              <view class="pill room__floor">{{ floorText(item.floorNo) }}</view>
              <view v-if="item.roomType" class="pill pill--blue room__type">{{ item.roomType }}</view>
            </view>
            <view class="room__beds">
              <text class="room__free" :class="{ 'is-empty': !(item.freeBeds > 0) }">
                空闲 {{ item.freeBeds || 0 }}
              </text>
              <text class="room__total"> / 共 {{ item.totalBeds || 0 }} 床</text>
            </view>
          </view>
          <view class="room__right">
            <view class="pill" :class="item.freeBeds > 0 ? 'pill--green' : 'pill--gray'">
              {{ item.freeBeds > 0 ? '可选取' : '暂无空床' }}
            </view>
            <view class="room__arrow">
              <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
            </view>
          </view>
        </view>
      </view>

      <EmptyState v-else :text="errorText || '该楼栋暂无可选房间'" icon="grid" />
    </view>
  </view>
</template>

<style lang="scss" scoped>
.head {
  padding: 12rpx 4rpx 24rpx;
}

.head__title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: $c-text;
}

.head__sub {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: $c-text-sub;
}

.room {
  display: flex;
  align-items: center;
  padding: 26rpx;
}

.room + .room {
  margin-top: 20rpx;
}

.room__icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.room__body {
  flex: 1;
  min-width: 0;
  margin: 0 16rpx 0 20rpx;
}

.room__title-row {
  display: flex;
  align-items: center;
}

.room__no {
  font-size: 32rpx;
  font-weight: 700;
  color: $c-text;
}

.room__floor {
  margin-left: 14rpx;
  color: $c-primary-dark;
  background-color: $c-primary-light;
}

.room__type {
  margin-left: 10rpx;
}

.room__beds {
  display: flex;
  align-items: center;
  margin-top: 12rpx;
}

.room__free {
  font-size: 25rpx;
  font-weight: 600;
  color: $c-primary;

  &.is-empty {
    color: $c-text-placeholder;
  }
}

.room__total {
  font-size: 23rpx;
  color: $c-text-sub;
}

.room__right {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.room__arrow {
  margin-left: 8rpx;
  display: flex;
  align-items: center;
}

.state {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 80rpx 0;
}

.state__text {
  font-size: 26rpx;
  color: $c-text-placeholder;
}
</style>
