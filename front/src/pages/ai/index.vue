<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '../../components/NavBar.vue'
import AppIcon from '../../components/AppIcon.vue'
import { getAiData, askAi } from '../../api/index'

const tip = ref({ title: '', content: '', time: '' })
const functions = ref([])
const question = ref('')
const answer = ref('')
const answerTag = ref('')
const loading = ref(false)

onShow(() => {
  loadData()
})

async function loadData() {
  const res = await getAiData()
  tip.value = res.tip
  functions.value = res.functions
}

function go(item) {
  uni.navigateTo({ url: item.url })
}

function ask(text) {
  const q = (text || question.value).trim()
  if (!q) {
    uni.showToast({ title: '请输入问题', icon: 'none' })
    return
  }
  if (loading.value) return
  question.value = q
  loading.value = true
  answer.value = ''
  answerTag.value = ''
  askAi(q)
    .then((res) => {
      // 小程序/文本展示不解析 Markdown，去掉粗体标记避免出现 ** 原文
      answer.value = (res.answer || '').replace(/\*\*(.+?)\*\*/g, '$1')
      answerTag.value = res.degraded ? '规则引擎' : '大模型 · ' + (res.model || 'AI')
    })
    .catch((e) => {
      answer.value = `抱歉，AI 助手暂时无法回答：${(e && e.message) || '请求失败'}，请稍后重试。`
      answerTag.value = ''
    })
    .finally(() => {
      loading.value = false
    })
}

function quickAsk(item) {
  ask(`帮我看看${item.name}相关的情况`)
}

function onInput(e) {
  question.value = e.detail.value
}

function onRight() {
  uni.showToast({ title: 'AI 助手 24 小时在线', icon: 'none' })
}
</script>

<template>
  <view class="page page--bar page--grad">
    <NavBar title="AI 助手" right-icon="message" @right="onRight" />

    <view class="wrap">
      <view class="hero">
        <view class="hero__top">
          <view class="hero__badge">
            <AppIcon name="star" :size="34" color="#FFFFFF" :stroke="2" />
          </view>
          <view class="hero__title-box">
            <text class="hero__title">智能学习助手</text>
            <text class="hero__sub">考勤 · 成绩 · 空闲教室一站式问答</text>
          </view>
        </view>
        <view class="hero__bubble">
          <text class="hero__bubble-title">{{ tip.title }}</text>
          <text class="hero__bubble-text">{{ tip.content }}</text>
          <text class="hero__bubble-time">{{ tip.time }}</text>
        </view>
      </view>

      <view class="sec">
        <view class="sec__head">
          <text class="sec__title">智能功能</text>
        </view>
        <view class="grid">
          <view
            v-for="item in functions"
            :key="item.key"
            class="grid__item card press"
            @tap="quickAsk(item)"
          >
            <view class="grid__icon" :style="{ background: item.bg }">
              <AppIcon :name="item.icon" :size="36" :color="item.color" />
            </view>
            <text class="grid__name">{{ item.name }}</text>
            <text class="grid__desc ell">{{ item.desc }}</text>
            <view class="grid__go" @tap.stop="go(item)">
              <AppIcon name="chevron-right" :size="22" color="#B4BCC8" />
            </view>
          </view>
        </view>
      </view>

      <view v-if="loading" class="card dialog">
        <text class="dialog__question">{{ question }}</text>
        <view class="dialog__loading">
          <view class="dot" />
          <view class="dot dot--2" />
          <view class="dot dot--3" />
          <text class="dialog__loading-text">正在思考…</text>
        </view>
      </view>

      <view v-else-if="answer" class="card dialog">
        <text class="dialog__question">{{ question }}</text>
        <view class="dialog__answer">
          <view class="dialog__avatar">
            <AppIcon name="star" :size="26" color="#FFFFFF" :stroke="2" />
          </view>
          <text class="dialog__text">{{ answer }}</text>
        </view>
        <view v-if="answerTag" class="dialog__tag">
          <text class="dialog__tag-text">{{ answerTag }}</text>
        </view>
      </view>
    </view>

    <view class="ask safe-bottom">
      <view class="ask__inner">
        <AppIcon name="message" :size="32" color="#8A94A6" />
        <input
          class="ask__input"
          :value="question"
          confirm-type="send"
          placeholder="输入你的问题，如：本月出勤率多少？"
          placeholder-class="ask__ph"
          @input="onInput"
          @confirm="ask()"
        />
      </view>
      <view class="ask__btn press" @tap="ask()">
        <text class="ask__btn-text">提问</text>
      </view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.hero {
  margin-top: 8rpx;
  padding: 32rpx;
  border-radius: $radius-lg;
  background: $grad-blue;
  box-shadow: 0 14rpx 30rpx rgba(57, 129, 237, 0.26);
}

.hero__top {
  display: flex;
  align-items: center;
}

.hero__badge {
  width: 84rpx;
  height: 84rpx;
  border-radius: 26rpx;
  background-color: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero__title-box {
  margin-left: 22rpx;
  display: flex;
  flex-direction: column;
}

.hero__title {
  font-size: 34rpx;
  font-weight: 700;
  color: #ffffff;
}

.hero__sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.84);
}

.hero__bubble {
  margin-top: 26rpx;
  padding: 24rpx;
  border-radius: $radius;
  background-color: rgba(255, 255, 255, 0.16);
}

.hero__bubble-title {
  font-size: 25rpx;
  font-weight: 600;
  color: #ffffff;
}

.hero__bubble-text {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.92);
}

.hero__bubble-time {
  display: block;
  margin-top: 12rpx;
  font-size: 21rpx;
  color: rgba(255, 255, 255, 0.7);
}

.grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.grid__item {
  position: relative;
  width: calc((100% - 20rpx) / 2);
  margin-bottom: 20rpx;
  padding: 26rpx 24rpx;
  box-sizing: border-box;
}

.grid__icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.grid__name {
  display: block;
  margin-top: 18rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: $c-text;
}

.grid__desc {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $c-text-sub;
}

.grid__go {
  position: absolute;
  right: 20rpx;
  top: 24rpx;
  width: 40rpx;
  height: 40rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dialog {
  margin-top: $gap;
  padding: 26rpx;
}

.dialog__question {
  display: block;
  align-self: flex-end;
  font-size: 26rpx;
  color: $c-text;
  padding: 18rpx 22rpx;
  border-radius: 20rpx 20rpx 4rpx 20rpx;
  background-color: $c-primary-light;
  line-height: 1.5;
}

.dialog__answer {
  display: flex;
  margin-top: 22rpx;
}

.dialog__avatar {
  width: 52rpx;
  height: 52rpx;
  border-radius: 50%;
  background: $grad-blue;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.dialog__text {
  flex: 1;
  min-width: 0;
  margin-left: 16rpx;
  font-size: 26rpx;
  line-height: 1.7;
  color: $c-text;
}

.dialog__loading {
  display: flex;
  align-items: center;
  margin-top: 22rpx;
}

.dialog__tag {
  margin-top: 16rpx;
  margin-left: 68rpx;
}

.dialog__tag-text {
  display: inline-block;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  font-size: 20rpx;
  color: $c-text-sub;
  background-color: #f2f6f3;
}

.dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background-color: $c-blue;
  margin-right: 10rpx;
  animation: blink 1s infinite ease-in-out;

  &--2 {
    animation-delay: 0.2s;
  }

  &--3 {
    animation-delay: 0.4s;
  }
}

.dialog__loading-text {
  margin-left: 8rpx;
  font-size: 23rpx;
  color: $c-text-sub;
}

.ask {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 40;
  padding: 16rpx $pad 20rpx;
  background-color: rgba(255, 255, 255, 0.98);
  box-shadow: $shadow-up;
  display: flex;
  align-items: center;
}

.ask__inner {
  flex: 1;
  min-width: 0;
  height: 84rpx;
  padding: 0 24rpx;
  border-radius: 999rpx;
  background-color: #f4f8f5;
  display: flex;
  align-items: center;
}

.ask__input {
  flex: 1;
  min-width: 0;
  margin-left: 12rpx;
  font-size: 25rpx;
  color: $c-text;
}

.ask__ph {
  font-size: 24rpx;
  color: $c-text-placeholder;
}

.ask__btn {
  width: 128rpx;
  height: 84rpx;
  margin-left: 16rpx;
  border-radius: 999rpx;
  background: $grad-blue;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10rpx 22rpx rgba(57, 129, 237, 0.26);
}

.ask__btn-text {
  font-size: 27rpx;
  font-weight: 600;
  color: #ffffff;
}

@keyframes blink {
  0%,
  100% {
    opacity: 0.3;
    transform: translateY(0);
  }
  50% {
    opacity: 1;
    transform: translateY(-4rpx);
  }
}
</style>