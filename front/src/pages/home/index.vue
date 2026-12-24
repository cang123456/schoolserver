<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getHomeMenus } from '../../api/index'

const user = ref({ name: '', studentNo: '', className: '', college: '', avatarText: '农' })
const menus = ref([])
const masked = ref(false)

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getHomeMenus()
  user.value = res.user
  menus.value = res.menus
}

function go(item) {
  uni.navigateTo({ url: item.url })
}

function goMessage() {
  uni.navigateTo({ url: '/pages/warning/index' })
}

function toggleMask() {
  masked.value = !masked.value
}
</script>

<template>
  <view class="page page--tab page--grad">
    <NavBar title="首页" :show-back="false" right-icon="bell" @right="goMessage" />

    <view class="wrap">
      <view class="profile">
        <view class="profile__avatar">
          <text class="profile__avatar-text">{{ user.avatarText }}</text>
        </view>
        <view class="profile__body">
          <view class="profile__name-row">
            <text class="profile__name">{{ masked ? '张*' : user.name }}</text>
            <view class="pill pill--green profile__pill">{{ user.className }}</view>
          </view>
          <text class="profile__sub">
            {{ masked ? '2023****58' : user.studentNo }} · {{ user.college }}
          </text>
        </view>
        <view class="profile__eye press" @tap="toggleMask">
          <AppIcon :name="masked ? 'eye' : 'settings'" :size="34" color="#8A94A6" />
        </view>
      </view>

      <view class="card board">
        <view class="board__head">
          <text class="sec__title">常用服务</text>
          <text class="sec__more">共 {{ menus.length }} 项</text>
        </view>
        <view
          v-for="(item, index) in menus"
          :key="item.key"
          class="menu"
          :class="{ 'is-last': index === menus.length - 1 }"
          @tap="go(item)"
        >
          <view class="menu__icon">
            <AppIcon :name="item.icon" :size="34" color="#3AAC6E" />
          </view>
          <text class="menu__label flex1">{{ item.name }}</text>
          <AppIcon name="chevron-right" :size="30" color="#C9D3CD" />
        </view>
      </view>
    </view>

    <TabBar active="index" />
  </view>
</template>

<style lang="scss" scoped>
.profile {
  display: flex;
  align-items: center;
  padding: 16rpx 4rpx 34rpx;
}

.profile__avatar {
  width: 112rpx;
  height: 112rpx;
  border-radius: 50%;
  background: $grad-green;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10rpx 22rpx rgba(58, 172, 110, 0.26);
}

.profile__avatar-text {
  font-size: 44rpx;
  font-weight: 700;
  color: #ffffff;
}

.profile__body {
  flex: 1;
  min-width: 0;
  margin-left: 24rpx;
}

.profile__name-row {
  display: flex;
  align-items: center;
}

.profile__name {
  font-size: 40rpx;
  font-weight: 700;
  color: $c-text;
}

.profile__pill {
  margin-left: 16rpx;
}

.profile__sub {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: $c-text-sub;
}

.profile__eye {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
}

.board {
  padding: 28rpx 28rpx 8rpx;
}

.board__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8rpx;
}

.menu {
  display: flex;
  align-items: center;
  height: 108rpx;

  & + & {
    border-top: 1px solid $c-line;
  }
}

.menu__icon {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.menu__label {
  margin-left: 22rpx;
  font-size: 29rpx;
  color: $c-text;
}
</style>