<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getClassrooms, bookClassroom } from '../../api/index'

const rooms = ref([])
const selectedId = ref(null)
const booked = ref({})
const onlyAvailable = ref(false)
const weekIndex = ref(2)
const dayIndex = ref(2)
const weeks = ['第15周', '第16周', '第17周']
const dayNames = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

const weekText = computed(() => `${weeks[weekIndex.value]} ${dayNames[dayIndex.value]}`)

const visibleRooms = computed(() =>
  onlyAvailable.value ? rooms.value.filter((r) => r.status === '可用') : rooms.value
)

const selectedRoom = computed(() => rooms.value.find((r) => r.id === selectedId.value) || null)

onShow(() => {
  loadData()
})

async function loadData() {
  rooms.value = await getClassrooms()
}

function onWeekChange(e) {
  weekIndex.value = Number(e.detail.value)
}

function onDayChange(e) {
  dayIndex.value = Number(e.detail.value)
}

function selectRoom(room) {
  if (booked.value[room.id]) {
    uni.showToast({ title: '该教室已预约', icon: 'none' })
    return
  }
  selectedId.value = selectedId.value === room.id ? null : room.id
}

function onFilter() {
  onlyAvailable.value = !onlyAvailable.value
  uni.showToast({
    title: onlyAvailable.value ? '仅显示可用教室' : '显示全部教室',
    icon: 'none'
  })
}

function cancelSelect() {
  selectedId.value = null
  uni.showToast({ title: '已取消选择', icon: 'none' })
}

async function confirmBook() {
  if (!selectedRoom.value) {
    uni.showToast({ title: '请先选择教室', icon: 'none' })
    return
  }
  const room = selectedRoom.value
  const res = await bookClassroom(room.id)
  if (res && res.supported === false) {
    // 后端未提供教室预约接口，保留本地提示，不伪造预约成功
    uni.showToast({ title: res.message, icon: 'none' })
    return
  }
  booked.value = Object.assign({}, booked.value, { [room.id]: true })
  selectedId.value = null
  uni.showToast({ title: '预约成功', icon: 'success' })
}
</script>

<template>
  <view class="page">
    <NavBar title="空教室推荐" right-icon="filter" @right="onFilter" />

    <view class="wrap">
      <view class="week-row">
        <text class="week-row__label">周次</text>
        <view class="week-row__right">
          <picker :range="weeks" :value="weekIndex" @change="onWeekChange">
            <view class="week-row__pick">
              <text>{{ weeks[weekIndex] }}</text>
            </view>
          </picker>
          <picker :range="dayNames" :value="dayIndex" @change="onDayChange">
            <view class="week-row__pick">
              <text>{{ dayNames[dayIndex] }}</text>
            </view>
          </picker>
          <AppIcon name="chevron-down" :size="24" color="#8A94A6" />
        </view>
      </view>

      <view class="rooms">
        <view
          v-for="room in visibleRooms"
          :key="room.id"
          class="room card press"
          :class="{
            'is-selected': selectedId === room.id,
            'is-booked': booked[room.id]
          }"
          @tap="selectRoom(room)"
        >
          <view class="room__top">
            <AppIcon name="temp" :size="26" color="#3AAC6E" />
            <text class="room__open">{{ room.openText }}</text>
            <text class="room__temp">{{ room.temp }}</text>
          </view>
          <view class="room__main">
            <view class="room__info">
              <text class="room__name">{{ room.building }} · {{ room.room }}</text>
              <text class="room__meta">可容纳 {{ room.capacity }} 人 · {{ room.equipment }}</text>
            </view>
            <view
              class="pill"
              :class="
                booked[room.id]
                  ? 'pill--blue'
                  : room.status === '可用'
                  ? 'pill--green'
                  : 'pill--orange'
              "
            >
              {{ booked[room.id] ? '已预约' : room.status }}
            </view>
          </view>
          <view class="room__bottom">
            <text class="room__floor">{{ room.floor }}</text>
            <text class="room__time">{{ weekText }} {{ room.status === '可用' ? '全天空闲' : '部分时段空闲' }}</text>
          </view>
        </view>
      </view>

      <view v-if="!visibleRooms.length" class="card">
        <view class="none">暂无符合条件的空教室</view>
      </view>
    </view>

    <view class="bottom">
      <view class="bottom__inner">
        <view class="bottom__btn btn btn--ghost press" @tap="cancelSelect">取消</view>
        <view
          class="bottom__btn btn press"
          :class="selectedRoom ? 'btn--primary' : 'btn--disabled'"
          @tap="confirmBook"
        >
          {{ selectedRoom ? `确认预约 ${selectedRoom.room}` : '确认预约' }}
        </view>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.page {
  padding-bottom: 220rpx;
}

.week-row {
  margin-top: 8rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4rpx;
}

.week-row__label {
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}

.week-row__right {
  display: flex;
  align-items: center;
}

.week-row__pick {
  height: 52rpx;
  padding: 0 16rpx;
  margin-right: 8rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  display: flex;
  align-items: center;
  font-size: 24rpx;
  color: $c-primary-dark;
  box-shadow: $shadow-card;
}

.rooms {
  margin-top: $gap;
}

.room {
  padding: 22rpx 26rpx;
  border: 2rpx solid transparent;

  & + & {
    margin-top: $gap;
  }

  &.is-selected {
    border-color: $c-primary;
    box-shadow: 0 8rpx 24rpx rgba(58, 172, 110, 0.18);
  }

  &.is-booked {
    opacity: 0.55;
  }
}

.room__top {
  display: flex;
  align-items: center;
  padding-bottom: 16rpx;
  border-bottom: 1px dashed $c-line;
}

.room__open {
  flex: 1;
  margin-left: 8rpx;
  font-size: 22rpx;
  color: $c-primary;
}

.room__temp {
  font-size: 22rpx;
  color: $c-text-sub;
}

.room__main {
  display: flex;
  align-items: center;
  margin-top: 18rpx;
}

.room__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.room__name {
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
}

.room__meta {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.room__bottom {
  margin-top: 16rpx;
  display: flex;
  align-items: center;
}

.room__floor {
  font-size: 20rpx;
  color: $c-primary-dark;
  background-color: $c-primary-light;
  border-radius: 8rpx;
  padding: 4rpx 12rpx;
}

.room__time {
  margin-left: 12rpx;
  font-size: 20rpx;
  color: $c-text-placeholder;
}

.none {
  padding: 80rpx 0;
  text-align: center;
  font-size: 26rpx;
  color: $c-text-placeholder;
}

.bottom {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(255, 255, 255, 0.97);
  box-shadow: $shadow-up;
}

.bottom__inner {
  display: flex;
  padding: 20rpx 32rpx calc(24rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.bottom__btn {
  flex: 1;
  height: 92rpx;

  & + & {
    margin-left: $gap;
  }
}
</style>