<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  text: { type: String, default: '暂无数据' },
  icon: { type: String, default: 'doc' },
  size: { type: [String, Number], default: 72 }
})
</script>

<template>
  <view class="empty">
    <view class="empty__icon">
      <AppIcon :name="icon" :size="size" color="#C9D3CD" :stroke="1.5" />
    </view>
    <text class="empty__text">{{ text }}</text>
  </view>
</template>

<style lang="scss" scoped>
.empty {
  padding: 90rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty__icon {
  width: 140rpx;
  height: 140rpx;
  border-radius: 50%;
  background-color: #f4f7f5;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty__text {
  margin-top: 24rpx;
  font-size: 26rpx;
  color: $c-text-placeholder;
}
</style>