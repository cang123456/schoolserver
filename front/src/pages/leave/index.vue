<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getLeaves, submitLeave, cancelLeave, uploadLeaveAttachment } from '../../api/index'
import { BASE_URL } from '../../config'

/** 附件相对地址 → 可访问地址 */
const attachmentUrl = (path) => (path ? `${BASE_URL}${path}` : '')
/** 待审批 / 已通过 的申请可撤销 */
const canCancel = (item) => item.statusCode === 'PENDING' || item.statusCode === 'APPROVED'

const records = ref([])
const leaveType = ref('')
const startDate = ref('2026-12-22')
const endDate = ref('2026-12-23')
const reason = ref('')
const attachment = ref('')
const uploading = ref(false)
const submitting = ref(false)

onShow(async () => {
  records.value = await getLeaves()
  const cache = uni.getStorageSync('selectedLeaveType')
  if (cache) {
    leaveType.value = cache.name
    uni.removeStorageSync('selectedLeaveType')
  }
})

const typeText = computed(() => leaveType.value || '请选择请假类型')

function statusClass(status) {
  if (status === '已通过') return 'pill--green'
  if (status === '待审批') return 'pill--orange'
  if (status === '已撤销') return 'pill--gray'
  return 'pill--red'
}

function goType() {
  uni.navigateTo({ url: '/pages/leave-type/index' })
}

function onStart(e) {
  startDate.value = e.detail.value
}

function onEnd(e) {
  endDate.value = e.detail.value
}

function onReason(e) {
  reason.value = e.detail.value
}

async function submit() {
  if (submitting.value) return
  if (!leaveType.value) {
    uni.showToast({ title: '请选择请假类型', icon: 'none' })
    return
  }
  if (startDate.value > endDate.value) {
    uni.showToast({ title: '结束时间不能早于开始时间', icon: 'none' })
    return
  }
  if (reason.value.trim().length < 5) {
    uni.showToast({ title: '请假事由至少 5 个字', icon: 'none' })
    return
  }
  submitting.value = true
  uni.showLoading({ title: '提交中', mask: true })
  await submitLeave({
    type: leaveType.value,
    start: startDate.value,
    end: endDate.value,
    reason: reason.value.trim(),
    attachment: attachment.value
  })
  uni.hideLoading()
  submitting.value = false
  leaveType.value = ''
  reason.value = ''
  attachment.value = ''
  records.value = await getLeaves()
  uni.showToast({ title: '提交成功，等待审批', icon: 'none' })
}

/** 选择并上传佐证材料 */
async function pickAttachment() {
  if (uploading.value) return
  uploading.value = true
  uni.showLoading({ title: '上传中', mask: true })
  try {
    const url = await uploadLeaveAttachment()
    if (url) {
      attachment.value = url
      uni.showToast({ title: '附件已上传', icon: 'none' })
    }
  } finally {
    uni.hideLoading()
    uploading.value = false
  }
}

/** 预览表单里已上传的附件 */
function previewAttachment() {
  if (!attachmentUrl(attachment.value)) return
  uni.previewImage({ urls: [attachmentUrl(attachment.value)] })
}

/** 预览某条记录里的附件 */
function previewAttachmentItem(item) {
  if (!item || !item.attachmentUrl) return
  uni.previewImage({ urls: [item.attachmentUrl] })
}

/** 撤销申请：二次确认后调用后端，已通过的申请会回滚考勤 */
function confirmCancel(item) {
  uni.showModal({
    title: '撤销申请',
    content: '撤销后如需请假请重新提交；已通过的申请会同步回滚对应的请假考勤。',
    success: async (res) => {
      if (!res.confirm) return
      uni.showLoading({ title: '处理中', mask: true })
      try {
        const result = await cancelLeave(item.id, '学生主动撤销')
        uni.hideLoading()
        records.value = await getLeaves()
        const tip = result.attendanceRolledBack
          ? `已撤销，回滚 ${result.attendanceRolledBack} 条考勤`
          : '已撤销该申请'
        uni.showToast({ title: tip, icon: 'none' })
      } catch (e) {
        uni.hideLoading()
      }
    }
  })
}

function onRight() {
  uni.showToast({ title: `共 ${records.value.length} 条请假记录`, icon: 'none' })
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="请假申请" right-icon="list" @right="onRight" />

    <view class="wrap">
      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">申请记录</text>
          <text class="sec__more">共 {{ records.length }} 条</text>
        </view>
        <view v-for="item in records" :key="item.id" class="card record">
          <view class="record__icon">
            <AppIcon name="doc" :size="34" color="#3AAC6E" />
          </view>
          <view class="record__body">
            <view class="record__title-row">
              <text class="record__type">{{ item.type }}</text>
              <view class="pill" :class="statusClass(item.status)">{{ item.status }}</view>
            </view>
            <text class="record__time ell">{{ item.start }} 至 {{ item.end }}</text>
            <text class="record__reason ell">{{ item.reason }}</text>
            <view v-if="item.attachment || canCancel(item)" class="record__ops">
              <text v-if="item.attachment" class="record__link" @tap="previewAttachmentItem(item)">
                查看附件
              </text>
              <text v-if="canCancel(item)" class="record__cancel" @tap="confirmCancel(item)">撤销申请</text>
            </view>
          </view>
        </view>
      </view>

      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">新建申请</text>
        </view>
        <view class="card form">
          <view class="field" @tap="goType">
            <text class="field__label">请假类型</text>
            <view class="field__value">
              <text class="field__text" :class="{ 'is-placeholder': !leaveType }">{{ typeText }}</text>
              <AppIcon name="chevron-right" :size="28" color="#C9D3CD" />
            </view>
          </view>
          <view class="divider" />
          <picker mode="date" :value="startDate" @change="onStart">
            <view class="field">
              <text class="field__label">开始时间</text>
              <view class="field__value">
                <text class="field__text">{{ startDate }}</text>
                <AppIcon name="calendar" :size="28" color="#C9D3CD" />
              </view>
            </view>
          </picker>
          <view class="divider" />
          <picker mode="date" :value="endDate" @change="onEnd">
            <view class="field">
              <text class="field__label">结束时间</text>
              <view class="field__value">
                <text class="field__text">{{ endDate }}</text>
                <AppIcon name="calendar" :size="28" color="#C9D3CD" />
              </view>
            </view>
          </picker>
          <view class="divider" />
          <view class="field" @tap="pickAttachment">
            <text class="field__label">佐证材料</text>
            <view class="field__value">
              <text class="field__text" :class="{ 'is-placeholder': !attachment }">
                {{ attachment ? '已上传，点击重新上传' : '选填，上传照片' }}
              </text>
              <text v-if="attachment" class="field__link" @tap.stop="previewAttachment">查看</text>
              <AppIcon name="plus" :size="26" color="#C9D3CD" />
            </view>
          </view>
          <view class="divider" />
          <view class="reason">
            <text class="field__label">请假事由</text>
            <textarea
              class="reason__input"
              :value="reason"
              maxlength="120"
              placeholder="请简要说明请假原因（不少于 5 个字）"
              placeholder-class="reason__ph"
              @input="onReason"
            />
            <text class="reason__count">{{ reason.length }}/120</text>
          </view>
        </view>
        <view class="btn btn--primary submit press" @tap="submit">提交申请</view>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.record {
  display: flex;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.record__icon {
  width: 68rpx;
  height: 68rpx;
  border-radius: 50%;
  background-color: $c-primary-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.record__body {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
}

.record__title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.record__type {
  font-size: 29rpx;
  font-weight: 600;
  color: $c-text;
}

.record__time {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.record__reason {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: $c-text-placeholder;
}

.record__ops {
  display: flex;
  align-items: center;
  margin-top: 12rpx;
}

.record__link {
  font-size: 23rpx;
  color: $c-blue;
}

.record__cancel {
  margin-left: 28rpx;
  font-size: 23rpx;
  color: $c-red;
}

.field__link {
  margin-right: 8rpx;
  font-size: 24rpx;
  color: $c-blue;
}

.form {
  padding: 4rpx 26rpx 26rpx;
}

.field__text {
  margin-right: 10rpx;
  font-size: 26rpx;
  color: $c-text;

  &.is-placeholder {
    color: $c-text-placeholder;
  }
}

.reason {
  position: relative;
  padding: 26rpx 0 8rpx;
}

.reason__input {
  width: 100%;
  height: 160rpx;
  margin-top: 18rpx;
  padding: 20rpx;
  box-sizing: border-box;
  border-radius: $radius-sm;
  background-color: #f7faf8;
  font-size: 26rpx;
  color: $c-text;
  line-height: 1.6;
}

.reason__ph {
  font-size: 25rpx;
  color: $c-text-placeholder;
}

.reason__count {
  position: absolute;
  right: 18rpx;
  bottom: 18rpx;
  font-size: 21rpx;
  color: $c-text-placeholder;
}

.submit {
  margin-top: 28rpx;
}
</style>