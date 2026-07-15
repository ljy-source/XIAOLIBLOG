import request from '@/utils/request'
import { getToken } from '@/utils/auth'

/**
 * AI 写作助手 API（编辑场景，需登录）。
 * 走统一 axios 封装，自动携带 token、统一错误提示。
 */

// 本地 Ollama(qwen3 推理模型) 生成较慢，且后端 agent.timeout-seconds=120，
// 这里给长任务单独放宽超时，避免前端 8s 默认超时先断（对话助手走 fetch 无此问题）。
const AI_TIMEOUT = 120000

// AI 能力状态：{ enabled, mock, model }（轻量查询，用默认超时即可）
export const getAgentStatus = () => request.get('/v1/user/agent/status')

// 生成摘要 → { summary }
export const genSummary = (payload) =>
  request.post('/v1/user/agent/summary', payload, { timeout: AI_TIMEOUT })

// 建议标签 → { tags: string[] }
export const genTags = (payload) =>
  request.post('/v1/user/agent/tags', payload, { timeout: AI_TIMEOUT })

// 全文润色 → { content }
export const polishContent = (payload) =>
  request.post('/v1/user/agent/polish', payload, { timeout: AI_TIMEOUT })

// 翻译正文 → { content }
export const translateContent = (payload) =>
  request.post('/v1/user/agent/translate', payload, { timeout: AI_TIMEOUT })

/**
 * 站点 AI 对话（SSE 流式）。
 * 采用原生 fetch + ReadableStream 消费 text/event-stream，
 * axios 拦截器默认返回 res.data，不适合流式场景。
 *
 * @param {string} message 用户消息
 * @param {string|null} conversationId 会话 ID（可不传，由服务端生成并通过 onMeta 回传）
 * @param {object} handlers { onMeta, onDelta, onDone, onError }
 * @returns {Promise<void>}
 */
export async function chatStream(message, conversationId, handlers = {}) {
  const token = getToken()
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers['Authorization'] = `Bearer ${token}`

  let res
  try {
    res = await fetch('/api/v1/agent/chat', {
      method: 'POST',
      headers,
      body: JSON.stringify({ message, conversationId: conversationId || '' })
    })
  } catch (e) {
    handlers.onError && handlers.onError('网络异常，无法连接 AI 服务')
    return
  }

  if (!res.ok) {
    let msg = `请求失败 (${res.status})`
    try {
      const data = await res.json()
      if (data && data.message) msg = data.message
    } catch (e) {
      /* ignore */
    }
    handlers.onError && handlers.onError(msg)
    return
  }

  const reader = res.body ? res.body.getReader() : null
  if (!reader) {
    handlers.onError && handlers.onError('AI 服务返回为空')
    return
  }
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    // SSE 事件以空行（\n\n）分隔
    let idx
    while ((idx = buffer.indexOf('\n\n')) >= 0) {
      const rawEvent = buffer.slice(0, idx)
      buffer = buffer.slice(idx + 2)
      const dataLines = rawEvent
        .split('\n')
        .filter((l) => l.startsWith('data:'))
      if (dataLines.length === 0) continue
      const payload = dataLines.map((l) => l.slice(5).trimStart()).join('\n')
      try {
        const evt = JSON.parse(payload)
        if (evt.type === 'meta') {
          handlers.onMeta && handlers.onMeta(evt.conversationId)
        } else if (evt.type === 'delta') {
          handlers.onDelta && handlers.onDelta(evt.content || '')
        } else if (evt.type === 'error') {
          handlers.onError && handlers.onError(evt.message)
        } else if (evt.type === 'done') {
          handlers.onDone && handlers.onDone()
        }
      } catch (e) {
        /* 忽略无法解析的帧 */
      }
    }
  }
  handlers.onDone && handlers.onDone()
}
