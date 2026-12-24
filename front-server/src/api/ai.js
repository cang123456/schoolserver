import { get, post } from './request'

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

// 同步问答（非流式，保留原有契约）
export const askAi = (question) => post('/ai/ask', { question })

// 模型接入状态：mode=rule/model、model、reachable 等
export const getAiStatus = () => get('/ai/status')

/**
 * 流式对话：POST /ai/chat，服务端返回 text/event-stream
 * 事件：meta -> delta* -> done | error
 * 返回 { abort }，调用方可主动中断
 */
export const chatAiStream = ({
  question,
  conversationId,
  onMeta,
  onDelta,
  onDone,
  onError
} = {}) => {
  const controller = new AbortController()
  const token = localStorage.getItem('token')

  const run = async () => {
    const resp = await fetch(`${API_BASE}/ai/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: JSON.stringify({ question, conversationId, stream: true }),
      signal: controller.signal
    })

    if (!resp.ok) {
      throw new Error(`HTTP ${resp.status}`)
    }
    if (!resp.body) {
      throw new Error('浏览器不支持流式响应')
    }

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    // 逐帧解析：空行分隔，帧内 event:/data: 成对出现
    const dispatch = (raw) => {
      const lines = raw.split('\n')
      let event = 'message'
      const dataLines = []
      lines.forEach((line) => {
        if (line.startsWith('event:')) {
          event = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trim())
        }
      })
      if (!dataLines.length) return
      let payload = dataLines.join('\n')
      try {
        payload = JSON.parse(payload)
      } catch (e) {
        // 非 JSON 帧按纯文本处理
      }
      if (event === 'meta') {
        onMeta && onMeta(payload)
      } else if (event === 'delta') {
        // 服务端 delta 结构为 {"text":"..."}，兼容纯字符串
        const text = typeof payload === 'string' ? payload : payload.text || payload.content || ''
        onDelta && onDelta(text)
      } else if (event === 'done') {
        onDone && onDone(payload)
      } else if (event === 'error') {
        onError && onError(payload)
        throw new Error('stream-error')
      }
    }

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let idx = buffer.indexOf('\n\n')
      while (idx >= 0) {
        const raw = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)
        if (raw.trim()) dispatch(raw)
        idx = buffer.indexOf('\n\n')
      }
    }
    if (buffer.trim()) dispatch(buffer)
  }

  const promise = run().catch((err) => {
    // 主动中断不算错误；error 帧已在 dispatch 内回调过
    if (err && (err.name === 'AbortError' || err.message === 'stream-error')) return
    onError && onError(err)
  })

  return {
    abort: () => controller.abort(),
    finished: promise
  }
}