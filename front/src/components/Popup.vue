<script setup>
import AppIcon from './AppIcon.vue'

const props = defineProps({
  show: { type: Boolean, default: false },
  title: { type: String, default: '' },
  showClose: { type: Boolean, default: true },
  maskClosable: { type: Boolean, default: true }
})

const emit = defineEmits(['update:show', 'close'])

function close() {
  emit('update:show', false)
  emit('close')
}

function onMask() {
  if (props.maskClosable) close()
}
</script>

<template>
  <view v-if="show" class="popup">
    <view class="popup__mask" @tap="onMask" />
    <view class="popup__panel">
      <view v-if="title || showClose" class="popup__head">
        <text class="popup__title">{{ title }}</text>
        <view v-if="showClose" class="popup__close press" @tap="close">
          <AppIcon name="close" :size="30" color="#8A94A6" />
        </view>
      </view>
      <view class="popup__body">
        <slot />
      </view>
      <view class="popup__foot safe-bottom">
        <slot name="foot" />
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.popup {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  z-index: 90;
}

.popup__mask {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  background-color: rgba(19, 32, 27, 0.45);
  animation: mask-in 0.2s ease;
}

.popup__panel {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  max-height: 86vh;
  background-color: #ffffff;
  border-radius: 32rpx 32rpx 0 0;
  padding: 0 32rpx;
  animation: panel-up 0.26s cubic-bezier(0.22, 0.76, 0.36, 1);
}

.popup__head {
  position: relative;
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.popup__title {
  font-size: 32rpx;
  font-weight: 600;
  color: $c-text;
}

.popup__close {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 56rpx;
  height: 56rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.popup__body {
  max-height: 60vh;
  overflow-y: auto;
  padding-bottom: 8rpx;
}

.popup__foot {
  padding: 16rpx 0 24rpx;
}

@keyframes mask-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes panel-up {
  from {
    transform: translateY(100%);
  }
  to {
    transform: translateY(0);
  }
}
</style>