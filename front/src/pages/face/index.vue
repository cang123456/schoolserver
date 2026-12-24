<script setup>
import { computed, ref, onUnmounted } from 'vue'
import { onShow, onHide } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getFaceStatus, enrollFace, verifyFace, uploadFile } from '../../api/face'
import { checkIn, getTodayAttendance } from '../../api/index'
import { BASE_URL, TOKEN_KEY } from '../../config'

const status = ref(null)
const mode = ref('checkin')
const agreed = ref(false)
/** 自动识别状态：idle 未开始 / scanning 识别中 / paused 连续不通过已暂停 / success 已完成 / error 已终止 */
const autoState = ref('idle')
const submitting = ref(false)
const cameraReady = ref(false)
const cameraError = ref('')
const result = ref(null)
/** 今日已签到但未签退：自动识别不再重复打卡，改为手动点击「签退打卡」 */
const needSignOut = ref(false)

let stream = null
let videoEl = null
/** 自动识别轮次令牌，变化即代表当前轮应停止 */
let runSeq = 0
/** 打卡互斥锁：同一时刻只允许一次核验打卡请求，避免自动/手动并发重复写考勤 */
let punching = false

const enabled = computed(() => !!status.value && status.value.enabled !== false)
const enrolled = computed(() => !!status.value && status.value.enrolled === true)
const locked = computed(() => !!status.value && status.value.locked === true)
const modeTitle = computed(() => (mode.value === 'enroll' ? '人脸录入' : '人脸打卡'))
const tipText = computed(() =>
  mode.value === 'enroll'
    ? '请正对镜头、光线均匀，拍 1 张清晰照片即可完成录入'
    : '打开页面后自动识别人脸并完成打卡，无需手动操作；请正对镜头、光线均匀'
)

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

onShow(() => {
  if (autoState.value !== 'scanning') {
    autoState.value = 'idle'
    needSignOut.value = false
  }
  loadStatus()
  setTimeout(startCamera, 150)
})

onHide(() => {
  stopAuto()
  stopCamera()
})

onUnmounted(() => {
  stopAuto()
  stopCamera()
})

async function loadStatus() {
  try {
    status.value = await getFaceStatus()
  } catch (e) {
    status.value = null
  }
  if (!enabled.value) return
  if (!enrolled.value) mode.value = 'enroll'
  tryStartAuto()
}

function switchMode(m) {
  stopAuto()
  mode.value = m
  result.value = null
  autoState.value = 'idle'
  needSignOut.value = false
  if (m === 'checkin') setTimeout(tryStartAuto, 300)
}

/* ---------------------------- 摄像头（H5 实时预览） ---------------------------- */

function stopStream() {
  if (stream) {
    try {
      stream.getTracks().forEach((t) => t.stop())
    } catch (e) {
      // 忽略停止失败
    }
    stream = null
  }
}

function stopCamera() {
  stopStream()
  if (videoEl && videoEl.parentNode) videoEl.parentNode.removeChild(videoEl)
  videoEl = null
  cameraReady.value = false
  const stage = typeof document !== 'undefined' ? document.getElementById('face-stage') : null
  if (stage) stage.innerHTML = ''
}

async function startCamera() {
  cameraError.value = ''
  // #ifdef H5
  if (stream && videoEl) return
  if (typeof navigator === 'undefined' || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    cameraError.value = '当前浏览器不支持摄像头预览（需 localhost 或 HTTPS），请改用下方「拍照 / 选择照片」'
    return
  }
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'user', width: { ideal: 640 }, height: { ideal: 480 } },
      audio: false
    })
    // 页面切换回来时 DOM 可能尚未挂载，短暂重试定位预览容器
    let stage = document.getElementById('face-stage')
    for (let i = 0; !stage && i < 6; i++) {
      await sleep(150)
      stage = document.getElementById('face-stage')
    }
    if (!stage) {
      stopStream()
      cameraError.value = '摄像头预览容器未就绪，请改用下方「拍照 / 选择照片」'
      return
    }
    videoEl = document.createElement('video')
    videoEl.autoplay = true
    videoEl.muted = true
    videoEl.playsInline = true
    videoEl.setAttribute('playsinline', 'true')
    videoEl.style.width = '100%'
    videoEl.style.height = '100%'
    videoEl.style.objectFit = 'cover'
    videoEl.style.transform = 'scaleX(-1)'
    videoEl.srcObject = stream
    stage.innerHTML = ''
    stage.appendChild(videoEl)
    cameraReady.value = true
    tryStartAuto()
  } catch (e) {
    cameraReady.value = false
    cameraError.value = `无法打开摄像头（${(e && e.name) || '权限被拒绝'}），请允许权限或改用下方「拍照 / 选择照片」`
  }
  // #endif
  // #ifndef H5
  cameraError.value = '当前端不支持实时预览，请使用下方「拍照 / 选择照片」'
  // #endif
}

/* ---------------------------- 抓帧与上传 ---------------------------- */

function grabFrame() {
  return new Promise((resolve, reject) => {
    try {
      const vw = videoEl.videoWidth || 640
      const vh = videoEl.videoHeight || 480
      const scale = Math.min(1, 640 / Math.max(vw, vh))
      const canvas = document.createElement('canvas')
      canvas.width = Math.round(vw * scale)
      canvas.height = Math.round(vh * scale)
      const ctx = canvas.getContext('2d')
      // 镜像还原，避免保存的画面与预览左右相反
      ctx.translate(canvas.width, 0)
      ctx.scale(-1, 1)
      ctx.drawImage(videoEl, 0, 0, canvas.width, canvas.height)
      canvas.toBlob(
        (blob) => (blob ? resolve(blob) : reject(new Error('抓帧失败'))),
        'image/jpeg',
        0.9
      )
    } catch (e) {
      reject(e)
    }
  })
}

async function uploadBlob(blob) {
  // #ifdef H5
  const token = uni.getStorageSync(TOKEN_KEY)
  const fd = new FormData()
  fd.append('file', blob, `face-${Date.now()}.jpg`)
  const res = await fetch(`${BASE_URL}/system/file/upload`, {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : {},
    body: fd
  })
  const body = await res.json().catch(() => null)
  if (body && (body.code === 200 || body.code === 0) && body.data && body.data.url) {
    return body.data.url
  }
  throw new Error((body && body.msg) || `上传失败(${res.status})`)
  // #endif
  // #ifndef H5
  const data = await uploadFile(blob)
  return data.url
  // #endif
}

/** 降级：通过系统相机 / 相册选 1 张照片并上传，返回图片地址 */
function pickFallback() {
  return new Promise((resolve, reject) => {
    uni.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
      success: async (res) => {
        const path = res.tempFilePaths && res.tempFilePaths[0]
        if (!path) {
          resolve('')
          return
        }
        try {
          const data = await uploadFile(path)
          resolve(data.url)
        } catch (e) {
          reject(e)
        }
      },
      fail: () => resolve('')
    })
  })
}

/** 取一张当前画面（优先摄像头实时抓帧，失败或不可用时退回系统相机/相册） */
async function captureOne() {
  // #ifdef H5
  if (cameraReady.value && videoEl && videoEl.videoWidth) {
    try {
      const blob = await grabFrame()
      return await uploadBlob(blob)
    } catch (e) {
      // 抓帧失败则退回系统相机
    }
  }
  // #endif
  return await pickFallback()
}

/* ---------------------------- 单张录入 ---------------------------- */

/** 用一张已上传的照片完成录入，成功后切回打卡并自动开始识别 */
async function submitEnroll(url) {
  const res = await enrollFace({ imageUrls: [url], imageUrl: url })
  result.value = {
    ok: true,
    title: '人脸录入成功',
    detail: `${res.quality != null ? `质量分 ${res.quality}` : '底照已保存'}，正在自动识别打卡…`
  }
  agreed.value = false
  mode.value = 'checkin'
  await loadStatus()
  uni.showToast({ title: '录入成功', icon: 'success' })
  setTimeout(tryStartAuto, 400)
}

async function enrollOnce(useFallback = false) {
  if (submitting.value) return
  if (!agreed.value) {
    uni.showToast({ title: '请先勾选同意人脸信息采集告知', icon: 'none' })
    return
  }
  submitting.value = true
  result.value = null
  try {
    const url = useFallback ? await pickFallback() : await captureOne()
    if (!url) return
    await submitEnroll(url)
  } catch (e) {
    result.value = {
      ok: false,
      title: '录入失败',
      detail: (e && e.message) || '请稍后重试'
    }
  } finally {
    submitting.value = false
  }
}

/** 录入模式下改用相册/系统相机选 1 张照片 */
function pickAndEnroll() {
  enrollOnce(true)
}

/* ---------------------------- 自动识别打卡 ---------------------------- */

/** 停止当前自动识别轮次 */
function stopAuto() {
  runSeq++
  if (autoState.value === 'scanning') autoState.value = 'idle'
}

function tryStartAuto() {
  if (mode.value !== 'checkin' || !enabled.value || !enrolled.value || locked.value) return
  if (!cameraReady.value || autoState.value === 'scanning') return
  startAuto()
}

function startAuto() {
  stopAuto()
  if (mode.value !== 'checkin' || !enabled.value || !enrolled.value || locked.value) return
  if (!cameraReady.value) return
  const token = runSeq
  autoState.value = 'scanning'
  result.value = null
  autoLoop(token)
}

function checkResult(res) {
  return {
    ok: true,
    title: res.message || '打卡成功',
    detail: res.faceDegraded
      ? res.faceMessage || '人脸核验未通过，已按默认规则记录'
      : `相似度 ${res.faceScore != null ? res.faceScore : '-'} 分 · ${
          res.type === 'OUT' ? '签退' : '签到'
        } ${res.time || ''}`
  }
}

/** 核验并打卡：先静默预检，通过才真正写考勤，避免误写降级记录 */
async function verifyAndCheck(url) {
  const v = await verifyFace({ imageUrl: url })
  if (!v || !v.passed) {
    return {
      ok: false,
      retryable: true,
      remainingRetry: v && v.remainingRetry,
      message: (v && v.message) || '人脸与底照不匹配'
    }
  }
  const res = await checkIn({ imageUrl: url, livenessFrames: [] })
  return { ok: true, res }
}

async function autoLoop(token) {
  // 先确认今日打卡状态：已签到就绝不再自动打一次，避免再次打开页面把签退也自动打掉
  try {
    const today = await getTodayAttendance()
    if (token !== runSeq) return
    if (today && today.signedIn) {
      needSignOut.value = !today.signedOut
      autoState.value = 'success'
      result.value = today.signedOut
        ? { ok: true, title: '今日已完成打卡', detail: '今日已完成签到与签退，无需重复打卡' }
        : {
            ok: true,
            title: '今日已签到',
            detail: `签到时间 ${today.signInTime || '-'}，如需签退请点击「签退打卡」`
          }
      return
    }
  } catch (e) {
    // 查询失败不影响后续识别
  }
  if (token !== runSeq) return
  needSignOut.value = false

  await sleep(600)
  let mismatches = 0
  let emptyErrors = 0
  while (token === runSeq && mode.value === 'checkin') {
    if (!enabled.value || !enrolled.value || locked.value) return
    if (!cameraReady.value || !videoEl || !videoEl.videoWidth) return
    if (punching) {
      await sleep(600)
      continue
    }
    try {
      const blob = await grabFrame()
      const url = await uploadBlob(blob)
      if (token !== runSeq) return
      const v = await verifyFace({ imageUrl: url })
      if (token !== runSeq) return
      if (v && v.passed) {
        // 核验通过后加锁打卡，令牌失效或已打过则不再写考勤
        if (punching) continue
        punching = true
        try {
          if (token !== runSeq) return
          const res = await checkIn({ imageUrl: url, livenessFrames: [] })
          if (token !== runSeq) return
          autoState.value = 'success'
          needSignOut.value = false
          result.value = checkResult(res)
          uni.showToast({ title: res.message || '打卡成功', icon: 'success' })
          return
        } finally {
          punching = false
        }
      }
      // 核验不通过会累计失败次数，连续 2 次即暂停，避免触发 10 分钟锁定
      mismatches++
      emptyErrors = 0
      if (mismatches >= 2 || (v && v.remainingRetry === 0)) {
        autoState.value = 'paused'
        result.value = {
          ok: false,
          title: '识别未通过',
          detail:
            v && v.remainingRetry === 0
              ? '失败次数过多，请 10 分钟后再试'
              : `${(v && v.message) || '人脸与底照不匹配'}，请正对镜头、光线充足后点击「重新识别」`
        }
        return
      }
    } catch (e) {
      const msg = (e && e.message) || ''
      // 锁定、已完成打卡等终止类错误直接停止
      if (msg.indexOf('锁定') >= 0 || msg.indexOf('10 分钟') >= 0 || msg.indexOf('今日已完成') >= 0) {
        autoState.value = msg.indexOf('今日已完成') >= 0 ? 'success' : 'error'
        result.value = { ok: msg.indexOf('今日已完成') >= 0, title: '人脸打卡', detail: msg }
        return
      }
      // 未检测到人脸等瞬时错误：静默重试，连续多次失败则暂停
      emptyErrors++
      if (emptyErrors >= 8) {
        autoState.value = 'paused'
        result.value = { ok: false, title: '未检测到人脸', detail: msg || '请正对镜头、光线充足后点击「重新识别」' }
        return
      }
    }
    await sleep(1500)
  }
}

/** 手动单张拍照打卡：无摄像头时的兜底、或今日已签到后的手动签退 */
async function manualPunch(useFallback = false) {
  if (submitting.value || punching) return
  stopAuto()
  submitting.value = true
  punching = true
  result.value = null
  try {
    const url = useFallback ? await pickFallback() : await captureOne()
    if (!url) return
    const r = await verifyAndCheck(url)
    if (!r.ok) {
      result.value = {
        ok: false,
        title: '识别未通过',
        detail: r.remainingRetry === 0 ? '失败次数过多，请 10 分钟后再试' : r.message
      }
      return
    }
    autoState.value = 'success'
    needSignOut.value = false
    result.value = checkResult(r.res)
    uni.showToast({ title: r.res.message || '打卡成功', icon: 'success' })
  } catch (e) {
    result.value = {
      ok: false,
      title: '打卡失败',
      detail: (e && e.message) || '请稍后重试'
    }
  } finally {
    punching = false
    submitting.value = false
  }
}
</script>

<template>
  <view class="page page--grad">
    <NavBar title="人脸打卡" />

    <view class="wrap">
      <!-- 服务状态 -->
      <view class="card status">
        <view class="status__head">
          <view class="status__dot" :class="{ 'is-off': !enabled || !status || status.serviceReachable === false }" />
          <text class="status__title">{{ enabled ? '人脸识别已启用' : '人脸功能未启用' }}</text>
          <text v-if="enabled" class="pill" :class="enrolled ? 'pill--green' : 'pill--orange'">
            {{ enrolled ? '已录入' : '未录入' }}
          </text>
        </view>
        <text v-if="status && enabled" class="status__sub">
          模型 {{ status.model || 'w600k_mbf' }} · 阈值 {{ status.threshold }} · 活体 {{ status.liveness }} ·
          {{ status.serviceReachable === false ? '推理服务离线（打卡降级为定位记录）' : '推理服务正常' }}
        </text>
        <text v-else-if="status" class="status__sub">当前未开启人脸能力，请使用首页「一键打卡」。</text>
        <text v-else class="status__sub">无法获取人脸服务状态，请检查后端是否启动。</text>
      </view>

      <!-- 模式切换 -->
      <view v-if="enabled && enrolled" class="tabs">
        <view class="tabs__item press" :class="{ 'is-active': mode === 'checkin' }" @tap="switchMode('checkin')">
          <AppIcon name="check-circle" :size="28" :color="mode === 'checkin' ? '#FFFFFF' : '#3AAC6E'" />
          <text class="tabs__text">人脸打卡</text>
        </view>
        <view class="tabs__item press" :class="{ 'is-active': mode === 'enroll' }" @tap="switchMode('enroll')">
          <AppIcon name="face" :size="28" :color="mode === 'enroll' ? '#FFFFFF' : '#3AAC6E'" />
          <text class="tabs__text">重新录入</text>
        </view>
      </view>

      <!-- 识别区 -->
      <view class="card panel">
        <view class="panel__head">
          <text class="sec__title">{{ modeTitle }}</text>
          <text v-if="mode === 'checkin'" class="panel__count">
            {{ autoState === 'scanning' ? '自动识别中…' : autoState === 'success' ? '已完成' : '' }}
          </text>
        </view>
        <text class="panel__tip">{{ tipText }}</text>

        <view class="stage">
          <view id="face-stage" class="stage__video" />
          <view v-if="!cameraReady" class="stage__empty">
            <AppIcon name="camera" :size="64" color="#B4BCC8" :stroke="1.6" />
            <text class="stage__empty-text">{{ cameraError || '正在打开摄像头…' }}</text>
          </view>
          <view v-if="cameraReady" class="stage__guide" />
          <text v-if="mode === 'checkin' && autoState === 'scanning'" class="stage__scan">
            正在自动识别人脸，请正对镜头…
          </text>
        </view>

        <view class="panel__actions">
          <!-- 录入：拍 1 张照片即完成 -->
          <template v-if="mode === 'enroll'">
            <view class="btn press" :class="submitting ? 'btn--disabled' : 'btn--primary'" @tap="enrollOnce()">
              {{ submitting ? '录入中…' : cameraReady ? '拍照录入' : '拍照 / 选择照片' }}
            </view>
            <view v-if="cameraReady" class="panel__link" @tap="pickAndEnroll">改用相册/系统相机</view>
          </template>

          <!-- 打卡：自动识别，失败后可手动重试；已签到后手动签退 -->
          <template v-else>
            <view v-if="!cameraReady" class="btn btn--primary press" @tap="manualPunch()">
              {{ submitting ? '识别中…' : '拍照打卡' }}
            </view>
            <view
              v-else-if="needSignOut"
              class="btn btn--primary press"
              @tap="manualPunch()"
            >
              {{ submitting ? '识别中…' : '签退打卡' }}
            </view>
            <view
              v-else-if="autoState === 'paused'"
              class="btn btn--primary press"
              @tap="startAuto"
            >
              重新识别
            </view>
            <view
              v-if="cameraReady && autoState !== 'scanning' && !needSignOut"
              class="panel__link"
              @tap="manualPunch(true)"
            >
              改用相册/系统相机
            </view>
          </template>
        </view>

        <!-- 首次录入告知 -->
        <view v-if="mode === 'enroll'" class="agree" @tap="agreed = !agreed">
          <view class="agree__box" :class="{ 'is-on': agreed }">
            <AppIcon v-if="agreed" name="check-circle" :size="22" color="#FFFFFF" />
          </view>
          <text class="agree__text">
            我已知悉人脸底照仅用于校园考勤核验，照片与特征按校方策略留存并定期清理，可随时重新录入。
          </text>
        </view>

        <text v-if="locked" class="warn">失败次数过多，请 10 分钟后再试</text>
        <text v-else-if="enabled && status && status.serviceReachable === false" class="warn">
          推理服务离线，打卡将按定位记录
        </text>
      </view>

      <!-- 结果 -->
      <view v-if="result" class="card result" :class="result.ok ? 'result--ok' : 'result--err'">
        <text class="result__title">{{ result.title }}</text>
        <text class="result__detail">{{ result.detail }}</text>
      </view>

      <view class="card note">
        <text class="note__text">
          小提示：人脸打卡为「可选增强」方式，核验通过后记录相似度；未通过仍可按定位规则记录并标记降级。
        </text>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.page {
  padding-bottom: 60rpx;
}

.status {
  padding: 28rpx;
}

.status__head {
  display: flex;
  align-items: center;
}

.status__dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background-color: $c-primary;
  margin-right: 12rpx;

  &.is-off {
    background-color: $c-orange;
  }
}

.status__title {
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
  flex: 1;
}

.status__sub {
  display: block;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: $c-text-sub;
  line-height: 1.6;
}

.tabs {
  display: flex;
  margin-top: $gap;
  padding: 8rpx;
  border-radius: 999rpx;
  background-color: #ffffff;
  box-shadow: $shadow-card;
}

.tabs__item {
  flex: 1;
  height: 76rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  &.is-active {
    background: $grad-green;
  }
}

.tabs__text {
  margin-left: 8rpx;
  font-size: 26rpx;
  color: $c-primary;

  .tabs__item.is-active & {
    color: #ffffff;
    font-weight: 600;
  }
}

.panel {
  margin-top: $gap;
  padding: 28rpx;
}

.panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel__count {
  font-size: 24rpx;
  color: $c-primary;
}

.panel__tip {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: $c-text-sub;
  line-height: 1.6;
}

.stage {
  position: relative;
  margin-top: 20rpx;
  height: 460rpx;
  border-radius: $radius;
  background-color: #0f1a14;
  overflow: hidden;
}

.stage__video {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
}

.stage__empty {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 0 40rpx;
}

.stage__empty-text {
  margin-top: 16rpx;
  font-size: 22rpx;
  color: #9aa7b3;
  text-align: center;
  line-height: 1.6;
}

.stage__guide {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 280rpx;
  height: 360rpx;
  margin-left: -140rpx;
  margin-top: -180rpx;
  border: 4rpx solid rgba(87, 197, 139, 0.85);
  border-radius: 50%;
  pointer-events: none;
}

.stage__scan {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 12rpx 0;
  text-align: center;
  font-size: 22rpx;
  color: #ffffff;
  background-color: rgba(15, 26, 20, 0.55);
  pointer-events: none;
}

.panel__actions {
  margin-top: 24rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.panel__actions .btn {
  width: 100%;
}

.panel__link {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: $c-blue;
}

.agree {
  display: flex;
  align-items: flex-start;
  margin-top: 24rpx;
  padding: 18rpx 20rpx;
  border-radius: 16rpx;
  background-color: #f7faf8;
}

.agree__box {
  width: 36rpx;
  height: 36rpx;
  flex-shrink: 0;
  margin-right: 14rpx;
  border-radius: 8rpx;
  border: 2rpx solid $c-line;
  background-color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;

  &.is-on {
    background-color: $c-primary;
    border-color: $c-primary;
  }
}

.agree__text {
  flex: 1;
  font-size: 22rpx;
  color: $c-text-sub;
  line-height: 1.6;
}

.warn {
  display: block;
  margin-top: 18rpx;
  font-size: 22rpx;
  color: $c-orange;
}

.result {
  margin-top: $gap;
  padding: 28rpx;

  &--ok {
    border-left: 8rpx solid $c-primary;
  }

  &--err {
    border-left: 8rpx solid $c-red;
  }
}

.result__title {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: $c-text;
}

.result__detail {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: $c-text-sub;
  line-height: 1.6;
}

.note {
  margin-top: $gap;
  padding: 24rpx;
  background-color: $c-primary-light;
}

.note__text {
  font-size: 22rpx;
  color: $c-primary-dark;
  line-height: 1.6;
}
</style>
