<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getLeaveTypes } from '../../api/index'

const types = ref([])
const keyword = ref('')

onShow(() => {
  loadData()
})

async function loadData() {
  types.value = await getLeaveTypes()
}

const shown = computed(() =>
  types.value.filter((item) => item.name.indexOf(keyword.value) > -1 || item.desc.indexOf(keyword.value) > -1)
)

function choose(item) {
  uni.setStorageSync('selectedLeaveType', item)
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/leave/index' })
  }
}

function onInput(e) {
  keyword.value = e.detail.value
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="请假类型" :show-right="false" />

    <view class="wrap">
      <view class="search">
        <AppIcon name="search" :size="32" color="#8A94A6" />
        <input
          class="search__input"
          :value="keyword"
          placeholder="搜索请假类型"
          placeholder-class="search__ph"
          @input="onInput"
        />
      </view>

      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">选择类型</text>
          <text class="sec__more">{{ shown.length }} 种</text>
        </view>

        <view v-for="item in shown" :key="item.id" class="card type press" @tap="choose(item)">
          <view class="type__icon" :style="{ background: item.bg }">
            <AppIcon :name="item.icon" :size="38" :color="item.color" />
          </view>
          <view class="type__body">
            <text class="type__name">{{ item.name }}</text>
            <text class="type__desc ell">{{ item.desc }}</text>
          </view>
          <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
        </view>

        <EmptyState v-if="!shown.length" text="没有匹配的请假类型" icon="doc" />
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.search {
  display: flex;
  align-items: center;
  height: 84rpx;
  padding: 0 24rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  border: 2rpx solid rgba(58, 172, 110, 0.18);
  box-shadow: $shadow-card;
}

.search__input {
  flex: 1;
  min-width: 0;
  margin-left: 14rpx;
  font-size: 26rpx;
  color: $c-text;
}

.search__ph {
  font-size: 25rpx;
  color: $c-text-placeholder;
}

.type {
  display: flex;
  align-items: center;
  padding: 26rpx 24rpx;

  & + & {
    margin-top: 20rpx;
  }
}

.type__icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 26rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.type__body {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}

.type__name {
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
}

.type__desc {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}
</style>