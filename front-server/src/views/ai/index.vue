<template>
  <div class="page ai-page">
    <div class="ai-layout">
      <!-- 快捷问题 -->
      <div class="panel quick-panel">
        <div class="panel-title">快捷提问</div>
        <div class="quick-list">
          <div
            v-for="item in quickQuestions"
            :key="item"
            class="quick-item"
            @click="handleQuick(item)"
          >
            <el-icon><ChatLineRound /></el-icon>
            <span>{{ item }}</span>
          </div>
        </div>
        <div class="quick-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>AI 助手基于系统内的考勤、请假、成绩与预警数据分析，仅作为辅助决策参考。</span>
        </div>
      </div>

      <!-- 对话区 -->
      <div class="panel chat-panel">
        <div class="panel-head">
          <div class="panel-title">
            AI 智能助手
            <span class="mode-badge" :class="modeClass">{{ modeText }}</span>
          </div>
          <el-button link type="primary" :icon="Delete" @click="handleClear">清空对话</el-button>
        </div>

        <div ref="scrollRef" class="chat-body">
          <div v-for="(msg, index) in messages" :key="index" class="msg" :class="msg.role">
            <div class="msg-avatar">
              <template v-if="msg.role === 'ai'">
                <el-icon><MagicStick /></el-icon>
              </template>
              <template v-else>{{ userInitial }}</template>
            </div>
            <div class="msg-main">
              <div class="bubble">
                <template v-if="msg.content">{{ msg.content }}</template>
                <span v-if="msg.loading" class="dots">
                  <span class="dot"></span><span class="dot"></span><span class="dot"></span>
                </span>
                <span v-else-if="msg.streaming" class="cursor"></span>
              </div>

              <!-- 元信息：工具引用、降级原因、耗时、token、操作 -->
              <div v-if="msg.role === 'ai' && msg.meta" class="msg-meta">
                <template v-if="msg.meta.degraded">
                  <el-tag size="small" type="warning" effect="plain">规则兜底</el-tag>
                  <span class="meta-reason">{{ degradeText(msg.meta.degradedReason) }}</span>
                </template>
                <template v-else>
                  <el-tag
                    v-for="tool in msg.meta.tools || []"
                    :key="tool"
                    size="small"
                    type="success"
                    effect="plain"
                  >
                    {{ tool }}
                  </el-tag>
                </template>
                <span v-if="msg.meta.latencyMs" class="meta-item">{{ msg.meta.latencyMs }} ms</span>
                <span v-if="msg.meta.tokens" class="meta-item">{{ tokenText(msg.meta.tokens) }}</span>
                <span class="meta-actions">
                  <el-icon class="meta-btn" title="复制回答" @click="handleCopy(msg)"><CopyDocument /></el-icon>
                  <el-icon
                    v-if="index === messages.length - 1 && !msg.streaming"
                    class="meta-btn"
                    title="重新生成"
                    @click="handleRetry"
                  >
                    <Refresh />
                  </el-icon>
                </span>
              </div>
            </div>
          </div>
        </div>

        <div class="chat-input">
          <el-input
            v-model="input"
            type="textarea"
            :rows="2"
            resize="none"
            maxlength="200"
            show-word-limit
            placeholder="请输入问题，例如：近 7 天出勤率如何？"
            @keydown.enter.exact.prevent="handleSend"
          />
          <el-button v-if="streaming" type="danger" plain :icon="VideoPause" @click="handleStop">
            停止
          </el-button>
          <el-button
            v-else
            type="primary"
            :loading="thinking"
            :disabled="!input.trim()"
            @click="handleSend"
          >
            发送
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ChatLineRound,
  InfoFilled,
  MagicStick,
  Delete,
  CopyDocument,
  Refresh,
  VideoPause
} from '@element-plus/icons-vue'
import { askAi, chatAiStream, getAiStatus } from '@/api/ai'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const userInitial = computed(() => (userStore.displayName || '我').slice(0, 1))

const quickQuestions = [
  '近 7 天各班级出勤率如何？',
  '当前有多少待审批的请假？',
  '学业预警处理流程是什么？',
  '近期迟到早退情况分析',
  '如何查询空闲教室？'
]

const WELCOME =
  '你好，我是河南农大智慧考勤系统的 AI 助手。你可以询问考勤统计、请假审批、学业预警处理建议，或查询空闲教室安排。'

const messages = ref([{ role: 'ai', content: WELCOME }])
const input = ref('')
const thinking = ref(false) // 等待首个字节（模型未开始输出）
const streaming = ref(false) // 正在流式输出
const scrollRef = ref(null)
const conversationId = ref('')
const aiStatus = ref({})
const activeStream = ref(null)
const retryQuestion = ref('')

const modeText = computed(() => {
  if (!aiStatus.value || !aiStatus.value.enabled) return '规则引擎'
  return aiStatus.value.mode === 'model' ? aiStatus.value.model || '大模型' : '规则引擎'
})
const modeClass = computed(() => (aiStatus.value.mode === 'model' ? 'online' : 'offline'))

// 服务端 tokens 为 {prompt, completion}，兼容纯数字
const tokenText = (tokens) => {
  if (!tokens) return ''
  if (typeof tokens === 'number') return `${tokens} tokens`
  return `${tokens.prompt || 0}+${tokens.completion || 0} tokens`
}

const degradeText = (reason) => {
  const map = {
    'no-key': '未配置密钥',
    disabled: '未启用模型',
    'invalid-key': '密钥无效',
    'model-not-found': '模型不可用',
    'rate-limit': '触发限流',
    'server-error': '模型服务异常',
    timeout: '调用超时',
    network: '网络异常',
    'parse-error': '响应解析失败',
    empty: '模型返回空内容',
    sensitive: '内容涉及敏感问题'
  }
  return map[reason] || reason || '已降级'
}

const scrollToBottom = async () => {
  await nextTick()
  if (scrollRef.value) {
    scrollRef.value.scrollTop = scrollRef.value.scrollHeight
  }
}

// 非流式备用：SSE 不可用时回退同步接口，保证可用性
const fallbackAsk = async (msg, question) => {
  try {
    const res = await askAi(question)
    msg.content = res.answer || '暂无回答'
    msg.meta = {
      mode: res.mode || 'rule',
      model: res.model || '',
      degraded: res.degraded !== false,
      degradedReason: res.degradedReason,
      tools: res.tools || [],
      latencyMs: res.latencyMs,
      tokens: res.tokens
    }
  } catch (e) {
    msg.content = 'AI 助手暂时不可用，请稍后重试'
  }
}

const ask = (question) => {
  const text = String(question || '').trim()
  if (!text || thinking.value || streaming.value) return
  retryQuestion.value = text
  messages.value.push({ role: 'user', content: text })
  input.value = ''
  thinking.value = true
  scrollToBottom()

  const msg = { role: 'ai', content: '', loading: true, streaming: true, meta: null }
  messages.value.push(msg)
  const proxy = messages.value[messages.value.length - 1]
  scrollToBottom()

  // 服务端未开启流式时直接走同步接口
  if (aiStatus.value.stream === false) {
    thinking.value = false
    proxy.loading = false
    proxy.streaming = false
    fallbackAsk(proxy, text)
    return
  }

  const handle = chatAiStream({
    question: text,
    conversationId: conversationId.value || undefined,
    onMeta: (meta) => {
      if (!meta) return
      if (meta.conversationId) conversationId.value = meta.conversationId
      proxy.meta = { ...meta }
      proxy.loading = false
      thinking.value = false
    },
    onDelta: (chunk) => {
      if (!chunk) return
      proxy.loading = false
      proxy.content += chunk
      scrollToBottom()
    },
    onDone: (done) => {
      proxy.streaming = false
      proxy.loading = false
      streaming.value = false
      thinking.value = false
      activeStream.value = null
      if (done) {
        proxy.meta = {
          ...(proxy.meta || {}),
          latencyMs: done.latencyMs,
          tokens: done.tokens,
          mode: done.mode || proxy.meta?.mode,
          model: done.model || proxy.meta?.model,
          degraded: done.degraded,
          degradedReason: done.degradedReason
        }
        if (done.conversationId) conversationId.value = done.conversationId
      }
      if (!proxy.content) proxy.content = '暂无回答'
      scrollToBottom()
    },
    onError: (err) => {
      proxy.streaming = false
      proxy.loading = false
      streaming.value = false
      thinking.value = false
      activeStream.value = null
      // 已输出部分内容时保留，否则回退同步接口重试一次
      if (proxy.content) {
        ElMessage.warning('回答生成中断，可点击重新生成')
        return
      }
      fallbackAsk(proxy, text)
    }
  })
  activeStream.value = handle
  streaming.value = true
}

const handleSend = () => {
  ask(input.value)
}

const handleQuick = (item) => {
  ask(item)
}

const handleStop = () => {
  if (activeStream.value) {
    activeStream.value.abort()
    activeStream.value = null
  }
  streaming.value = false
  thinking.value = false
  const last = messages.value[messages.value.length - 1]
  if (last && last.role === 'ai') {
    last.loading = false
    last.streaming = false
    if (!last.content) last.content = '已停止生成'
  }
}

const handleRetry = () => {
  const question = retryQuestion.value
  if (!question || thinking.value || streaming.value) return
  // 移除最后一条 AI 回复后重新提问，保持上下文为同一问题
  if (messages.value.length && messages.value[messages.value.length - 1].role === 'ai') {
    messages.value.pop()
  }
  if (messages.value.length && messages.value[messages.value.length - 1].role === 'user') {
    messages.value.pop()
  }
  ask(question)
}

const handleCopy = async (msg) => {
  try {
    await navigator.clipboard.writeText(msg.content || '')
    ElMessage.success('已复制回答')
  } catch (e) {
    ElMessage.error('复制失败，请手动选择文本')
  }
}

const handleClear = () => {
  handleStop()
  conversationId.value = ''
  retryQuestion.value = ''
  messages.value = [{ role: 'ai', content: '对话已清空，你可以重新提问考勤统计、请假审批、学业预警等问题。' }]
}

onMounted(async () => {
  scrollToBottom()
  try {
    aiStatus.value = (await getAiStatus()) || {}
  } catch (e) {
    aiStatus.value = {}
  }
})

onBeforeUnmount(() => {
  if (activeStream.value) activeStream.value.abort()
})
</script>

<style scoped lang="scss">
.ai-page {
  height: calc(100vh - 64px);
  padding-bottom: 20px;
}

.ai-layout {
  display: flex;
  gap: 16px;
  height: 100%;
}

.quick-panel {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
}

.quick-list {
  margin-top: 16px;
  flex: 1;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 13px;
  color: var(--text-2);
  cursor: pointer;
  background: #f9fcf9;
  margin-bottom: 10px;
  transition: all 0.2s;
  line-height: 1.5;

  &:hover {
    background: var(--brand-light);
    color: var(--brand);
    transform: translateX(2px);
  }

  .el-icon {
    color: var(--brand);
    font-size: 15px;
    flex-shrink: 0;
  }
}

.quick-tip {
  display: flex;
  gap: 8px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.7;
  background: #f6fbf7;
  border-radius: 10px;
  padding: 12px;

  .el-icon {
    flex-shrink: 0;
    margin-top: 2px;
    color: var(--warning, #f5a93c);
  }
}

.chat-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding-bottom: 16px;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.mode-badge {
  font-size: 11px;
  font-weight: 400;
  padding: 2px 8px;
  border-radius: 8px;
  line-height: 1.6;

  &.online {
    color: var(--brand);
    background: var(--brand-light);
  }

  &.offline {
    color: var(--text-3);
    background: #f2f4f3;
  }
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px 4px 16px;
}

.msg {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;

  &.user {
    flex-direction: row-reverse;
  }
}

.msg-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 14px;
  color: #fff;
  background: linear-gradient(135deg, #3aac6e, #63c48f);
}

.msg.user .msg-avatar {
  background: linear-gradient(135deg, #3981ed, #6ba4f5);
}

.msg-main {
  max-width: 72%;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.msg.user .msg-main {
  align-items: flex-end;
}

.bubble {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.8;
  background: #f4faf6;
  color: var(--text-1);
  white-space: pre-wrap;
  word-break: break-word;
}

.msg.user .bubble {
  background: var(--brand);
  color: #fff;
}

.msg-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 11px;
  color: var(--text-3);
}

.meta-reason {
  color: var(--warning, #f5a93c);
}

.meta-item {
  color: var(--text-3);
}

.meta-actions {
  display: flex;
  gap: 6px;
  margin-left: 2px;
}

.meta-btn {
  cursor: pointer;
  font-size: 13px;
  color: var(--text-3);

  &:hover {
    color: var(--brand);
  }
}

.cursor {
  display: inline-block;
  width: 2px;
  height: 14px;
  background: var(--brand);
  margin-left: 2px;
  vertical-align: -2px;
  animation: blink 0.9s steps(1) infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

.dots {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 14px;

  .dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--brand);
    animation: bounce 1s infinite ease-in-out;

    &:nth-child(2) {
      animation-delay: 0.15s;
    }

    &:nth-child(3) {
      animation-delay: 0.3s;
    }
  }
}

@keyframes bounce {
  0%,
  80%,
  100% {
    transform: translateY(0);
    opacity: 0.4;
  }

  40% {
    transform: translateY(-4px);
    opacity: 1;
  }
}

.chat-input {
  display: flex;
  align-items: flex-end;
  gap: 12px;
  padding-top: 14px;
  border-top: 1px solid var(--line);

  .el-button {
    height: 40px;
    width: 90px;
  }
}
</style>