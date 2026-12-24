<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import TabBar from '../../components/TabBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getTeacherData } from '../../api/index'

const semesters = ref([])
const current = ref('')
const menus = ref([])
const user = ref({ name: '', college: '' })

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getTeacherData()
  semesters.value = res.semesters
  current.value = res.current
  menus.value = res.menus
  user.value = res.user
}

function onSemester(e) {
  current.value = semesters.value[e.detail.value]
  uni.showToast({ title: '已切换学期', icon: 'none' })
}

function go(item) {
  uni.navigateTo({ url: item.url })
}

function goCalendar() {
  uni.showToast({ title: '本周 5 门课程 · 12 节课', icon: 'none' })
}

function onRight() {
  uni.showToast({ title: '工作台设置', icon: 'none' })
}
</script>

<template>
  <view class="page page--tab page--grad">
    <NavBar title="教师工作台" right-icon="settings" @right="onRight" />

    <view class="wrap">
      <view class="term">
        <text class="term__label">当前学期</text>
        <picker mode="selector" :range="semesters" @change="onSemester">
          <view class="term__value press">
            <text class="term__text ell">{{ current }}</text>
            <AppIcon name="chevron-down" :size="26" color="#8A94A6" />
          </view>
        </picker>
      </view>

      <view class="cal press" @tap="goCalendar">
        <view class="cal__left">
          <view class="cal__icon">
            <AppIcon name="calendar" :size="44" color="#FFFFFF" :stroke="2" />
          </view>
          <view class="cal__body">
            <text class="cal__title">校历与课表</text>
            <text class="cal__sub">本周 5 门课程 · 12 节课</text>
          </view>
        </view>
        <view class="cal__arrow">
          <AppIcon name="chevron-right" :size="30" color="#FFFFFF" />
        </view>
      </view>

      <view class="card board">
        <view class="board__head">
          <text class="sec__title">教学工作</text>
          <text class="sec__more">{{ user.college }}</text>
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
          <view v-if="item.tag" class="pill" :class="item.tagType === 'red' ? 'pill--red' : 'pill--blue'">
            {{ item.tag }}
          </view>
          <AppIcon name="chevron-right" :size="30" color="#C9D3CD" />
        </view>
      </view>
    </view>

    <TabBar active="statistics" />
  </view>
</template>

<style lang="scss" scoped>
.term {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10rpx 4rpx 22rpx;
}

.term__label {
  font-size: 26rpx;
  color: $c-text-sub;
}

.term__value {
  display: flex;
  align-items: center;
  height: 56rpx;
  padding: 0 20rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  box-shadow: $shadow-card;
}

.term__text {
  max-width: 340rpx;
  font-size: 24rpx;
  color: $c-text;
  margin-right: 8rpx;
}

.cal {
  display: flex;
  align-items: center;
  padding: 34rpx 30rpx;
  border-radius: $radius-lg;
  background: $grad-blue;
  box-shadow: 0 14rpx 30rpx rgba(57, 129, 237, 0.26);
}

.cal__left {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
}

.cal__icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 24rpx;
  background-color: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
}

.cal__body {
  margin-left: 22rpx;
  display: flex;
  flex-direction: column;
}

.cal__title {
  font-size: 34rpx;
  font-weight: 700;
  color: #ffffff;
}

.cal__sub {
  margin-top: 10rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.86);
}

.cal__arrow {
  width: 48rpx;
  height: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.board {
  margin-top: $gap;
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
  height: 112rpx;

  & + & {
    border-top: 1px solid $c-line;
  }
}

.menu__icon {
  width: 66rpx;
  height: 66rpx;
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

.menu__label + .pill {
  margin-right: 12rpx;
}
</style>