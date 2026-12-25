<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getDormBuildings } from '../../api/dorm'

/** 楼栋性别 → 页面中文 */
const GENDER_TEXT = { M: '男生', F: '女生', MIX: '男女混住' }
/** 楼栋性别 → 标签配色 */
const GENDER_CLASS = { M: 'pill--blue', F: 'pill--orange', MIX: 'pill--gray' }

const list = ref([])
const loading = ref(true)
const errorText = ref('')

onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  errorText.value = ''
  try {
    const data = await getDormBuildings({ silent: true })
    list.value = Array.isArray(data) ? data : []
  } catch (err) {
    list.value = []
    errorText.value = (err && err.message) || '楼栋列表加载失败'
    uni.showToast({ title: errorText.value, icon: 'none' })
  } finally {
    loading.value = false
  }
}

function genderText(gender) {
  return GENDER_TEXT[gender] || gender || '不限'
}

function genderClass(gender) {
  return GENDER_CLASS[gender] || 'pill--gray'
}

function goRooms(item) {
  uni.navigateTo({
    url: `/pages/dorm/rooms?buildingId=${item.id}&buildingName=${encodeURIComponent(item.buildingName || '')}`
  })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="选择楼栋" :show-right="false" />

    <view class="wrap">
      <view class="head">
        <text class="head__title">选择宿舍楼栋</text>
        <text class="head__sub">共 {{ list.length }} 栋可选，点击进入房间列表</text>
      </view>

      <view v-if="loading" class="card state">
        <text class="state__text">加载中…</text>
      </view>

      <view v-else-if="list.length" class="list">
        <view v-for="item in list" :key="item.id" class="card bld press" @tap="goRooms(item)">
          <view class="bld__icon">
            <AppIcon name="home" :size="36" color="#3AAC6E" />
          </view>
          <view class="bld__body">
            <view class="bld__title-row">
              <text class="bld__name ell">{{ item.buildingName }}</text>
              <view class="pill" :class="genderClass(item.gender)">{{ genderText(item.gender) }}</view>
            </view>
            <text class="bld__meta ell">
              {{ item.area || '区域未填写' }}<text v-if="item.floors"> · 共 {{ item.floors }} 层</text>
            </text>
            <view class="bld__beds">
              <text class="bld__free" :class="{ 'is-empty': !(item.freeBeds > 0) }">
                空闲 {{ item.freeBeds || 0 }}
              </text>
              <text class="bld__total"> / 共 {{ item.totalBeds || 0 }} 床</text>
              <view class="pill bld__tag" :class="item.freeBeds > 0 ? 'pill--green' : 'pill--gray'">
                {{ item.freeBeds > 0 ? '可选取' : '暂无空床' }}
              </view>
            </view>
            <text v-if="item.remark" class="bld__remark ell">{{ item.remark }}</text>
          </view>
          <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
        </view>
      </view>

      <EmptyState v-else :text="errorText || '暂无符合条件的楼栋'" icon="home" />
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

.bld {
  display: flex;
  align-items: center;
  padding: 26rpx;
}

.bld + .bld {
  margin-top: $gap;
}

.bld__icon {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.bld__body {
  flex: 1;
  min-width: 0;
  margin: 0 16rpx 0 20rpx;
}

.bld__title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.bld__name {
  flex: 1;
  min-width: 0;
  margin-right: 12rpx;
  font-size: 31rpx;
  font-weight: 600;
  color: $c-text;
}

.bld__meta {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.bld__beds {
  display: flex;
  align-items: center;
  margin-top: 12rpx;
}

.bld__free {
  font-size: 25rpx;
  font-weight: 600;
  color: $c-primary;

  &.is-empty {
    color: $c-text-placeholder;
  }
}

.bld__total {
  font-size: 23rpx;
  color: $c-text-sub;
}

.bld__tag {
  margin-left: 14rpx;
}

.bld__remark {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: $c-text-placeholder;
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
