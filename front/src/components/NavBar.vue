<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  title: { type: String, default: '' },
  showBack: { type: Boolean, default: true },
  rightIcon: { type: String, default: 'eye' },
  showRight: { type: Boolean, default: true },
  fixed: { type: Boolean, default: true },
  bg: { type: String, default: 'transparent' },
  light: { type: Boolean, default: false }
})

const emit = defineEmits(['right', 'back'])

let statusBar = 0
try {
  const info = uni.getSystemInfoSync()
  statusBar = info.statusBarHeight || 0
} catch (e) {
  statusBar = 0
}

const wrapperStyle = computed(() => ({
  height: `calc(88rpx + ${statusBar}px)`
}))

const barStyle = computed(() => {
  const style = { background: props.bg }
  if (props.fixed) style.top = `${statusBar}px`
  return style
})

function onBack() {
  emit('back')
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/index/index' })
  }
}
</script>

<template>
  <view class="nav" :style="wrapperStyle">
    <view class="nav__bar" :class="{ 'is-fixed': fixed }" :style="barStyle">
      <view class="nav__side">
        <view v-if="showBack" class="nav__btn press" @tap="onBack">
          <AppIcon name="chevron-left" :size="40" :color="light ? '#FFFFFF' : '#1F2D3D'" :stroke="2" />
        </view>
      </view>
      <view class="nav__title ell" :class="{ 'is-light': light }">{{ title }}</view>
      <view class="nav__side nav__side--right">
        <view v-if="showRight" class="nav__btn press" @tap="emit('right')">
          <AppIcon :name="rightIcon" :size="38" :color="light ? '#FFFFFF' : '#8A94A6'" />
        </view>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.nav {
  position: relative;
  width: 100%;
  z-index: 30;
}

.nav__bar {
  height: 88rpx;
  display: flex;
  align-items: center;
  padding: 0 24rpx;

  &.is-fixed {
    position: fixed;
    left: 0;
    right: 0;
    z-index: 30;
  }
}

.nav__side {
  width: 88rpx;
  display: flex;
  align-items: center;

  &--right {
    justify-content: flex-end;
  }
}

.nav__btn {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.nav__title {
  flex: 1;
  text-align: center;
  font-size: 34rpx;
  font-weight: 600;
  color: $c-text;

  &.is-light {
    color: #ffffff;
  }
}
</style>