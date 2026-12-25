<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getMyDorm } from '../../api/dorm'
import { redirectToLogin } from '../../api/request'

const loading = ref(true)
const info = ref({ assigned: false })
const errorText = ref('')

const floorText = computed(() => {
  const f = info.value.floorNo
  return f !== null && f !== undefined && f !== '' ? `${f} 层` : '—'
})

const rows = computed(() => [
  { label: '楼栋', value: info.value.buildingName || '—' },
  { label: '楼层', value: floorText.value },
  { label: '房间号', value: info.value.roomNo || '—' },
  { label: '床位号', value: info.value.bedNo ? `${info.value.bedNo} 号床` : '—' },
  { label: '分配时间', value: info.value.assignedTime || '—' },
  { label: '选房批次', value: info.value.sessionName || '—' }
])

/** 401 统一清理登录态并跳登录页；返回 true 表示已处理 */
function handleAuthError(err) {
  const code = err && err.code
  // HTTP 401 已由请求封装自动跳转登录页
  if (err && err.statusCode === 401) return true
  if (code === 401) {
    uni.showToast({ title: err.message || '登录已失效，请重新登录', icon: 'none' })
    setTimeout(() => redirectToLogin(), 600)
    return true
  }
  return false
}

onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  errorText.value = ''
  try {
    const data = await getMyDorm({ silent: true })
    info.value = data && data.assigned ? data : { assigned: false }
  } catch (err) {
    info.value = { assigned: false }
    if (!handleAuthError(err)) {
      errorText.value = (err && err.message) || '宿舍信息加载失败'
      uni.showToast({ title: errorText.value, icon: 'none' })
    }
  } finally {
    loading.value = false
  }
}

function goBuildings() {
  uni.navigateTo({ url: '/pages/dorm/buildings' })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="我的宿舍" :show-right="false" />

    <view class="wrap">
      <view v-if="loading" class="card state">
        <text class="state__text">加载中…</text>
      </view>

      <template v-else-if="info.assigned">
        <view class="hero">
          <view class="hero__icon">
            <AppIcon name="home" :size="44" color="#FFFFFF" />
          </view>
          <view class="hero__body">
            <text class="hero__label">我的宿舍</text>
            <text class="hero__name ell">{{ info.buildingName || '宿舍楼' }}</text>
            <text class="hero__room">{{ floorText }} · {{ info.roomNo || '—' }} 房间 · {{ info.bedNo || '—' }} 号床</text>
          </view>
          <view class="hero__tag">已分配</view>
        </view>

        <view class="sec">
          <view class="sec__head">
            <text class="sec__title">分配详情</text>
          </view>
          <view class="card detail">
            <view v-for="(row, index) in rows" :key="row.label" class="detail__row">
              <text class="detail__label">{{ row.label }}</text>
              <text class="detail__value ell">{{ row.value }}</text>
            </view>
          </view>
          <view class="tips">
            <AppIcon name="alert" :size="26" color="#F5A93C" />
            <text class="tips__text">如需更换或释放床位，请联系宿舍管理员处理</text>
          </view>
        </view>
      </template>

      <template v-else>
        <EmptyState :text="errorText || '你还没有选择宿舍床位'" icon="home" />
        <view class="btn btn--primary press" @tap="goBuildings">去选房</view>
      </template>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.hero {
  margin-top: 12rpx;
  display: flex;
  align-items: center;
  padding: 34rpx 30rpx;
  border-radius: $radius-lg;
  background: $grad-green;
  box-shadow: $shadow-btn;
}

.hero__icon {
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.hero__body {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
  display: flex;
  flex-direction: column;
}

.hero__label {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.86);
}

.hero__name {
  margin-top: 6rpx;
  font-size: 38rpx;
  font-weight: 700;
  color: #ffffff;
}

.hero__room {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.92);
}

.hero__tag {
  height: 44rpx;
  padding: 0 18rpx;
  margin-left: 12rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  font-size: 22rpx;
  color: #ffffff;
  flex-shrink: 0;
}

.detail {
  padding: 6rpx 28rpx;
}

.detail__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26rpx 0;

  & + & {
    border-top: 1px solid $c-line;
  }
}

.detail__label {
  font-size: 27rpx;
  color: $c-text-sub;
  flex-shrink: 0;
}

.detail__value {
  margin-left: 28rpx;
  font-size: 27rpx;
  font-weight: 500;
  color: $c-text;
  text-align: right;
}

.tips {
  display: flex;
  align-items: center;
  margin: 22rpx 4rpx 0;
}

.tips__text {
  margin-left: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.state {
  margin-top: 12rpx;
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
