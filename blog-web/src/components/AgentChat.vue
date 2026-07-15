<template>
  <div v-if="enabled" class="agent-chat">
    <!-- 悬浮按钮 -->
    <transition name="agent-fab">
      <button
        v-if="!open"
        class="agent-fab"
        :title="enabled ? 'AI 助手' : 'AI 助手未启用'"
        :class="{ disabled: !enabled }"
        @click="openPanel"
      >
        <el-icon :size="22"><ChatDotRound /></el-icon>
      </button>
    </transition>

    <!-- 对话面板 -->
    <transition name="agent-panel">
      <div v-if="open" class="agent-panel">
        <div class="agent-header">
          <span class="agent-title">
            <el-icon><MagicStick /></el-icon>
            AI 助手
            <em v-if="mock" class="agent-badge">本地演示</em>
          </span>
          <span class="agent-header-actions">
            <el-icon class="agent-icon-btn" title="清空对话" @click.stop="clearConv">
              <Delete />
            </el-icon>
            <el-icon class="agent-icon-btn" title="收起" @click.stop="open = false">
              <ArrowDown />
            </el-icon>
          </span>
        </div>

        <div class="agent-body">
          <div ref="listRef" class="agent-messages">
            <div
              v-for="(m, i) in messages"
              :key="i"
              class="agent-msg"
              :class="m.role"
            >
              <div class="agent-bubble" v-if="m.role === 'assistant'" v-html="renderMarkdown(m.content)"></div>
              <div class="agent-bubble" v-else>{{ m.content || '…' }}</div>
            </div>
            <div v-if="streaming" class="agent-msg assistant">
              <div class="agent-bubble agent-typing">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>

          <div class="agent-input">
            <el-input
              v-model="input"
              type="textarea"
              :rows="2"
              resize="none"
              :disabled="streaming || !enabled"
              :placeholder="enabled ? '问问关于站内文章的任何问题…' : 'AI 助手未启用'"
              @keydown.enter.exact.prevent="send"
            />
            <el-button
              type="primary"
              :loading="streaming"
              :disabled="!enabled || !input.trim()"
              @click="send"
            >
              发送
            </el-button>
          </div>
          <p v-if="mock" class="agent-hint">
            本地演示模式：基于真实站点数据检索回答，未接入大模型。
          </p>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, MagicStick, Delete, ArrowDown } from '@element-plus/icons-vue'
import { getAgentStatus, chatStream } from '@/api/agent'
import { marked } from 'marked'
import { sanitizeHtml } from '@/utils/format'

const CONV_KEY = 'blog_agent_conversation_id'
const MSG_KEY = 'blog_agent_messages'

const open = ref(false)
const enabled = ref(false)
const mock = ref(false)
const streaming = ref(false)
const input = ref('')
const messages = reactive([])
const listRef = ref(null)
let conversationId = localStorage.getItem(CONV_KEY) || ''

onMounted(async () => {
  try {
    const data = await getAgentStatus()
    enabled.value = !!data?.enabled
    mock.value = !!data?.mock
  } catch (e) {
    enabled.value = false
  }
  // 刷新后恢复历史对话（仅恢复 role + content 文本）
  try {
    const saved = localStorage.getItem(MSG_KEY)
    if (saved) {
      const arr = JSON.parse(saved)
      if (Array.isArray(arr) && arr.length) {
        messages.push(...arr.map(m => ({ role: m.role, content: m.content || '' })))
      }
    }
  } catch (e) { /* ignore */ }
})

// 对话内容持久化：任何增改都写入 localStorage，刷新不丢失
watch(messages, (val) => {
  try {
    localStorage.setItem(MSG_KEY, JSON.stringify(val.map(m => ({ role: m.role, content: m.content }))))
  } catch (e) { /* ignore */ }
}, { deep: true })

async function openPanel() {
  if (!enabled.value) {
    ElMessage.info('AI 助手当前未启用')
    return
  }
  open.value = true
  if (messages.length === 0) {
    messages.push({
      role: 'assistant',
      content: '你好，我是这个博客的 AI 助手。问我任何关于站内文章的问题吧～'
    })
  }
}

function scrollToBottom() {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function clearConv() {
  conversationId = ''
  localStorage.removeItem(CONV_KEY)
  localStorage.removeItem(MSG_KEY)
  messages.splice(0, messages.length)
  messages.push({
    role: 'assistant',
    content: '对话已清空。问我任何关于站内文章的问题吧～'
  })
}

function send() {
  const text = input.value.trim()
  if (!text || streaming.value) return
  messages.push({ role: 'user', content: text })
  const assistant = reactive({ role: 'assistant', content: '' })
  messages.push(assistant)
  input.value = ''
  streaming.value = true
  scrollToBottom()

  chatStream(text, conversationId, {
    onMeta: (cid) => {
      if (cid) {
        conversationId = cid
        localStorage.setItem(CONV_KEY, cid)
      }
    },
    onDelta: (chunk) => {
      assistant.content += chunk
      scrollToBottom()
    },
    onError: (msg) => {
      assistant.content += `\n\n（出错了：${msg}）`
      ElMessage.error(msg)
    },
    onDone: () => {
      streaming.value = false
      scrollToBottom()
    }
  })
}

function renderMarkdown(text) {
  if (!text) return '…'
  try {
    // 1) 预处理：把裸 http(s) URL 包成 <url> 自动链接
    const processed = linkBareUrls(text)
    // 2) 配置 marked 并解析
    marked.setOptions({
      breaks: true,
      gfm: true,
    })
    let html = marked.parse(processed)
    // 3) 后处理：只保留真正的 http(s) 链接，其余（邮箱 autolink 等）还原为纯文本
    html = cleanLinks(html)
    // 4) 安全消毒：移除脚本/事件属性等，防止 AI 回复中的恶意 HTML 触发 XSS
    //    （与 MarkdownView 保持一致，必须经过白名单消毒再 v-html）
    return sanitizeHtml(html)
  } catch {
    return text
  }
}

/**
 * 将裸 URL（不在已有 []()/<> 链接语法中的）包裹成 <url> 自动链接
 */
function linkBareUrls(text) {
  return text.replace(/(?<!(\[|\(|<))(https?:\/\/[A-Za-z0-9\/._~:?=&%@#\-]+)/g, '<$&>')
}

/**
 * 渲染后清理：
 * - 保留 href 为 http(s): 或 mailto: 的 <a> 链接
 * - 其余 <a>（误包中文等非链接内容）unwrap 还原为纯文本
 */
function cleanLinks(html) {
  return html.replace(
    /<a\s([^>]*)>([\s\S]*?)<\/a>/gi,
    (match, attrs, content) => {
      const hrefMatch = attrs.match(/href="([^"]*)"/i)
      if (hrefMatch && /^(https?:\/\/|mailto:)/i.test(hrefMatch[1])) {
        return match // 合法链接，保留
      }
      return content // 非法链接，还原为纯文本
    }
  )
}
</script>

<style lang="scss" scoped>
.agent-chat {
  position: fixed;
  right: 24px;
  /* 上移，避免与右下角的音乐播放器悬浮按钮(bottom:24 + 56px)重叠 */
  bottom: 96px;
  z-index: var(--z-agent);
}

.agent-fab {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  border: none;
  cursor: pointer;
  color: #fff;
  background: var(--color-primary, #c44536);
  box-shadow: 0 8px 24px rgba(196, 69, 54, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.2s var(--ease-out), box-shadow 0.2s, opacity 0.3s var(--ease-out);

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 12px 28px rgba(196, 69, 54, 0.45);
  }

  &.disabled {
    background: #b9b4b0;
    box-shadow: none;
    cursor: not-allowed;
  }
}

.agent-panel {
  width: 360px;
  max-width: calc(100vw - 40px);
  height: 520px;
  max-height: calc(100vh - 60px);
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.18);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--color-border, #eee);
}

.agent-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background: linear-gradient(135deg, #c44536, #e3a87b);
  color: #fff;
  user-select: none;

  .agent-title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-weight: 600;
    letter-spacing: 1px;
  }

  .agent-badge {
    font-style: normal;
    font-size: 10px;
    padding: 1px 7px;
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.25);
    margin-left: 4px;
  }

  .agent-header-actions {
    display: inline-flex;
    gap: 8px;
  }

  .agent-icon-btn {
    cursor: pointer;
    opacity: 0.9;
    &:hover {
      opacity: 1;
    }
  }
}

.agent-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.agent-messages {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: var(--color-bg, #faf7f3);
}

.agent-msg {
  display: flex;

  &.user {
    justify-content: flex-end;
  }

  .agent-bubble {
    max-width: 80%;
    padding: 9px 12px;
    border-radius: 12px;
    font-size: 13px;
    line-height: 1.7;
    word-break: break-word;
  }

  &.user .agent-bubble {
    white-space: pre-wrap;
    background: var(--color-primary, #c44536);
    color: #fff;
    border-bottom-right-radius: 2px;
  }

  &.assistant .agent-bubble {
    background: #fff;
    color: var(--color-text, #333);
    border: 1px solid var(--color-border, #eee);
    border-bottom-left-radius: 2px;

    /* Markdown 渲染内容样式 */
    :deep(p) {
      margin: 0 0 8px;
      &:last-child { margin-bottom: 0; }
    }
    :deep(ul), :deep(ol) {
      margin: 4px 0;
      padding-left: 18px;
    }
    :deep(li) {
      margin-bottom: 2px;
      line-height: 1.6;
    }
    :deep(strong), :deep(b) { font-weight: 600; color: #222; }
    :deep(em), :deep(i) { font-style: italic; }
    :deep(a) {
      color: #1a73e8;
      text-decoration: underline;
      text-underline-offset: 2px;
      word-break: break-all;
      &:hover { color: #0d47a1; }
    }
    :deep(code) {
      background: #f5f0eb;
      padding: 1px 5px;
      border-radius: 4px;
      font-size: 12px;
      font-family: Consolas, Monaco, monospace;
    }
    :deep(pre) {
      background: #f5f0eb;
      padding: 8px 10px;
      border-radius: 6px;
      overflow-x: auto;
      margin: 6px 0;
      code { background: none; padding: 0; }
    }
    :deep(blockquote) {
      margin: 6px 0;
      padding: 4px 10px;
      border-left: 3px solid #e0d6cc;
      color: #666;
    }
    :deep(table) {
      width: 100%;
      border-collapse: collapse;
      margin: 6px 0;
      font-size: 12px;
      th, td {
        border: 1px solid #eee;
        padding: 4px 8px;
        text-align: left;
      }
      th { background: #faf7f3; font-weight: 600; }
    }
    :deep(h1), :deep(h2), :deep(h3), :deep(h4) {
      margin: 10px 0 4px;
      font-weight: 600;
      line-height: 1.3;
    }
    :deep(hr) { border: none; border-top: 1px solid #eee; margin: 8px 0; }
    :deep(img) { max-width: 100%; border-radius: 6px; }
  }
}

.agent-typing {
  display: inline-flex;
  gap: 4px;
  align-items: center;

  span {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #c9c2bb;
    animation: agent-blink 1.2s infinite both;
  }
  span:nth-child(2) {
    animation-delay: 0.2s;
  }
  span:nth-child(3) {
    animation-delay: 0.4s;
  }
}

@keyframes agent-blink {
  0%,
  80%,
  100% {
    opacity: 0.3;
  }
  40% {
    opacity: 1;
  }
}

.agent-input {
  display: flex;
  gap: 8px;
  padding: 10px 12px;
  border-top: 1px solid var(--color-border, #eee);
  background: #fff;
  align-items: flex-end;

  :deep(.el-textarea__inner) {
    box-shadow: none;
    border: 1px solid var(--color-border, #eee);
  }
}

.agent-hint {
  margin: 0;
  padding: 4px 12px 10px;
  font-size: 11px;
  color: var(--color-text-muted, #999);
  background: #fff;
}

.agent-panel-enter-active,
.agent-panel-leave-active {
  transition: opacity 0.25s var(--ease), transform 0.25s var(--ease-out);
}
.agent-panel-enter-from,
.agent-panel-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(0.98);
}

/* FAB 浮动按钮过渡 —— 淡入 + 微弹，与面板关闭衔接 */
.agent-fab-enter-active {
  transition: opacity 0.3s var(--ease-out), transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.agent-fab-leave-active {
  transition: opacity 0.15s var(--ease);
}
.agent-fab-enter-from {
  opacity: 0;
  transform: scale(0.6);
}
.agent-fab-leave-to {
  opacity: 0;
}
</style>
