<script setup>
import AppIcon from './AppIcon.vue'

const props = defineProps({
  active: { type: String, default: 'index' }
})

const items = [
  { key: 'index', label: '首页', icon: 'home', url: '/pages/index/index' },
  { key: 'statistics', label: '统计', icon: 'stats', url: '/pages/statistics/index' },
  { key: 'message', label: '消息', icon: 'bell', url: '/pages/warning/index' },
  { key: 'profile', label: '我的', icon: 'user', url: '/pages/profile/index' }
]

function switchTo(item) {
  if (item.key === props.active) return
  uni.reLaunch({ url: item.url })
}
</script>

<template>
  <view class="tabbar">
    <view class="tabbar__inner safe-bottom">
      <view
        v-for="item in items"
        :key="item.key"
        class="tabbar__item"
        :class="{ 'is-active': item.key === active }"
        @tap="switchTo(item)"
      >
        <AppIcon
          :name="item.icon"
          :size="44"
          :color="item.key === active ? '#3AAC6E' : '#B4BCC8'"
          :stroke="item.key === active ? 2.1 : 1.8"
        />
        <text class="tabbar__label">{{ item.label }}</text>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 40;
  background-color: rgba(255, 255, 255, 0.98);
  box-shadow: $shadow-up;
  border-radius: 28rpx 28rpx 0 0;
}

.tabbar__inner {
  height: 112rpx;
  display: flex;
  align-items: center;
}

.tabbar__item {
  flex: 1;
  height: 112rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  &.is-active .tabbar__label {
    color: $c-primary;
    font-weight: 600;
  }
}

.tabbar__label {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: $c-text-placeholder;
  line-height: 1;
}
</style>