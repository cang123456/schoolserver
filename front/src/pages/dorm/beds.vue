<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getDormBeds, selectDormBed } from '../../api/dorm'
import { redirectToLogin } from '../../api/request'

const STATE_TEXT = { free: '可选', taken: '已分配', disabled: '停用' }

const roomId = ref('')
const roomNo = ref('')
const buildingName = ref('')
const beds = ref([])
const loading = ref(true)
const errorText = ref('')
const selectedId = ref(null)
const submitting = ref(false)

const selectedBed = computed(() => beds.value.find((b) => b.id === selectedId.value) || null)
const freeCount = computed(() => beds.value.filter((b) => bedState(b) === 'free').length)
const roomTitle = computed(() => {
  const parts = [buildingName.value, roomNo.value ? `${roomNo.value} 房间` : ''].filter(Boolean)
  return parts.length ? parts.join(' · ') : '床位列表'
})

function decodeParam(value) {
  if (!value) return ''
  try {
    return decodeURIComponent(value)
  } catch (e) {
    return value
  }
}

onLoad((options = {}) => {
  roomId.value = options.roomId || ''
  roomNo.value = decodeParam(options.roomNo || '')
  buildingName.value = decodeParam(options.buildingName || '')
  loadBeds()
})

/** 床位状态：free 可选 / taken 已分配 / disabled 停用（以 status 为准，available 兜底） */
function bedState(bed) {
  if (!bed) return 'disabled'
  if (Number(bed.status) === 2) return 'disabled'
  if (Number(bed.status) === 1) return 'taken'
  return bed.available ? 'free' : 'taken'
}

async function loadBeds() {
  if (!roomId.value) {
    loading.value = false
    errorText.value = '缺少房间参数'
    return
  }
  loading.value = true
  errorText.value = ''
  try {
    const data = await getDormBeds(roomId.value, { silent: true })
    beds.value = Array.isArray(data) ? data : []
  } catch (err) {
    beds.value = []
    errorText.value = (err && err.message) || '床位列表加载失败'
    handleAuthError(err) || uni.showToast({ title: errorText.value, icon: 'none' })
  } finally {
    loading.value = false
  }
}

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

function onTapBed(bed) {
  // 仅可选床位可点击
  if (bedState(bed) !== 'free') return
  if (submitting.value) return
  selectedId.value = bed.id
  uni.showModal({
    title: '确认选房',
    content: `确认选择 ${roomTitle.value} ${bed.bedNo} 号床吗？提交后不可自行更换。`,
    confirmText: '确认选择',
    success: (res) => {
      if (res.confirm) {
        submit(bed)
      } else {
        selectedId.value = null
      }
    }
  })
}

async function submit(bed) {
  if (submitting.value || !bed) return
  submitting.value = true
  uni.showLoading({ title: '提交中', mask: true })
  let ok = false
  try {
    await selectDormBed(bed.id, { silent: true })
    ok = true
    uni.hideLoading()
    selectedId.value = null
    uni.showToast({ title: '选房成功', icon: 'success' })
    setTimeout(() => {
      uni.redirectTo({ url: '/pages/dorm/mine' })
    }, 500)
  } catch (err) {
    uni.hideLoading()
    handleSelectError(err)
  } finally {
    if (!ok) submitting.value = false
  }
}

function handleSelectError(err) {
  if (handleAuthError(err)) return
  const code = err && err.code
  const msg = (err && err.message) || '选房失败，请稍后重试'
  switch (code) {
    case 40300:
      // 非学生账号
      uni.showToast({ title: msg || '仅学生可参与选房', icon: 'none' })
      break
    case 40901:
      // 时段未开放（未开始 / 已结束 / 无开放批次）
      uni.showModal({
        title: '暂不可选房',
        content: msg,
        showCancel: false,
        confirmText: '知道了'
      })
      break
    case 40902:
      // 已选过宿舍：提示并前往我的宿舍
      selectedId.value = null
      uni.showModal({
        title: '已选过宿舍',
        content: msg || '你已选过宿舍，正在前往我的宿舍',
        showCancel: false,
        confirmText: '查看我的宿舍',
        success: () => {
          uni.redirectTo({ url: '/pages/dorm/mine' })
        }
      })
      break
    case 40903:
      // 床位被选走：重新拉取床位列表
      selectedId.value = null
      uni.showToast({ title: msg || '该床位已被其他同学选走', icon: 'none' })
      loadBeds()
      break
    default:
      // 40904 性别不符 / 40905 资源已停用 / 42900 操作过于频繁 及其它：展示后端提示
      uni.showToast({ title: msg, icon: 'none' })
  }
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="选择床位" :show-right="false" />

    <view class="wrap">
      <view class="card summary">
        <view class="summary__top">
          <view class="summary__icon">
            <AppIcon name="seat" :size="34" color="#3AAC6E" />
          </view>
          <view class="summary__body">
            <text class="summary__title ell">{{ roomTitle }}</text>
            <text class="summary__sub">当前可选 {{ freeCount }} / 共 {{ beds.length }} 个床位</text>
          </view>
        </view>
        <view class="legend">
          <view class="legend__item">
            <view class="legend__dot legend__dot--free" />
            <text class="legend__text">可选</text>
          </view>
          <view class="legend__item">
            <view class="legend__dot legend__dot--taken" />
            <text class="legend__text">已分配</text>
          </view>
          <view class="legend__item">
            <view class="legend__dot legend__dot--disabled" />
            <text class="legend__text">停用</text>
          </view>
        </view>
      </view>

      <view class="tip">
        <AppIcon name="alert" :size="26" color="#F5A93C" />
        <text class="tip__text">点击可选床位并确认即可完成选房，每人仅可选一个床位</text>
      </view>

      <view v-if="loading" class="card state">
        <text class="state__text">加载中…</text>
      </view>

      <view v-else-if="beds.length" class="beds">
        <view
          v-for="bed in beds"
          :key="bed.id"
          class="bed"
          :class="[
            `bed--${bedState(bed)}`,
            { 'is-selected': selectedId === bed.id, press: bedState(bed) === 'free' }
          ]"
          @tap="onTapBed(bed)"
        >
          <view class="bed__top">
            <AppIcon
              name="seat"
              :size="34"
              :color="bedState(bed) === 'free' ? (selectedId === bed.id ? '#FFFFFF' : '#3AAC6E') : '#B4BCC8'"
            />
            <view class="bed__badge">{{ STATE_TEXT[bedState(bed)] }}</view>
          </view>
          <text class="bed__no ell">{{ bed.bedNo }} 号床</text>
          <text v-if="bed.remark" class="bed__remark ell">{{ bed.remark }}</text>
        </view>
      </view>

      <EmptyState v-else :text="errorText || '该房间暂无床位信息'" icon="seat" />
    </view>
  </view>
</template>

<style lang="scss" scoped>
.summary {
  padding: 26rpx;
}

.summary__top {
  display: flex;
  align-items: center;
}

.summary__icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.summary__body {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
  display: flex;
  flex-direction: column;
}

.summary__title {
  font-size: 31rpx;
  font-weight: 600;
  color: $c-text;
}

.summary__sub {
  margin-top: 8rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.legend {
  display: flex;
  align-items: center;
  margin-top: 22rpx;
  padding-top: 20rpx;
  border-top: 1px dashed $c-line;
}

.legend__item {
  display: flex;
  align-items: center;
  margin-right: 32rpx;
}

.legend__dot {
  width: 18rpx;
  height: 18rpx;
  border-radius: 50%;
  margin-right: 8rpx;

  &--free {
    background-color: $c-primary;
  }

  &--taken {
    background-color: #f5a93c;
  }

  &--disabled {
    background-color: #c9d3cd;
  }
}

.legend__text {
  font-size: 22rpx;
  color: $c-text-sub;
}

.tip {
  display: flex;
  align-items: center;
  margin: 22rpx 4rpx 20rpx;
}

.tip__text {
  margin-left: 10rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.beds {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.bed {
  width: calc((100% - 20rpx) / 2);
  margin-bottom: 20rpx;
  padding: 24rpx;
  border-radius: $radius;
  background-color: $c-card;
  box-shadow: $shadow-card;
  border: 2rpx solid transparent;
  box-sizing: border-box;
}

.bed__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.bed__badge {
  height: 38rpx;
  padding: 0 14rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  font-size: 21rpx;
  line-height: 1;
}

.bed__no {
  display: block;
  margin-top: 20rpx;
  font-size: 32rpx;
  font-weight: 600;
  color: $c-text;
}

.bed__remark {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $c-text-placeholder;
}

.bed--free {
  border-color: rgba(58, 172, 110, 0.35);
  background-color: #f5fbf7;

  .bed__badge {
    color: $c-primary;
    background-color: $c-primary-light;
  }
}

.bed--taken {
  background-color: #f4f6f5;
  box-shadow: none;

  .bed__no {
    color: $c-text-sub;
  }

  .bed__badge {
    color: #b07a24;
    background-color: $c-orange-light;
  }
}

.bed--disabled {
  background-color: #f4f6f5;
  box-shadow: none;
  opacity: 0.72;

  .bed__no {
    color: $c-text-placeholder;
  }

  .bed__badge {
    color: #8d9a93;
    background-color: #f1f4f2;
  }
}

.bed.is-selected {
  border-color: $c-primary;
  background: $grad-green;
  box-shadow: 0 8rpx 24rpx rgba(58, 172, 110, 0.24);

  .bed__no {
    color: #ffffff;
  }

  .bed__remark {
    color: rgba(255, 255, 255, 0.85);
  }

  .bed__badge {
    color: #ffffff;
    background-color: rgba(255, 255, 255, 0.24);
  }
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
