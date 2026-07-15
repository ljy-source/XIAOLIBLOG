import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime.js'
import 'dayjs/locale/zh-cn.js'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

export function formatDate(value, fmt = 'YYYY-MM-DD HH:mm') {
  if (!value) return ''
  return dayjs(value).format(fmt)
}

export function fromNow(value) {
  if (!value) return ''
  return dayjs(value).fromNow()
}

export function formatDateOnly(value) {
  if (!value) return ''
  return dayjs(value).format('YYYY-MM-DD')
}

import DOMPurify from 'dompurify'

// 允许的标签白名单（基于 DOMPurify 的 allowlist 策略，比自研正则/DOM 遍历更可靠，经社区长期检验）
const SAFE_TAGS = new Set([
  'a', 'p', 'br', 'hr', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'strong', 'b', 'em', 'i', 'u', 's', 'del', 'code', 'pre', 'blockquote',
  'ul', 'ol', 'li', 'img', 'span', 'div', 'table', 'thead', 'tbody',
  'tr', 'th', 'td', 'sub', 'sup', 'mark', 'details', 'summary', 'figure', 'figcaption'
])
const SAFE_ATTRS = ['href', 'src', 'alt', 'title', 'class', 'width', 'height', 'loading', 'target', 'rel']

// 外链自动加 target=_blank + rel=noopener，阻断 window.opener 钓鱼
DOMPurify.addHook('afterSanitizeAttributes', (node) => {
  if (node.tagName === 'A') {
    const href = node.getAttribute('href') || ''
    if (/^https?:/i.test(href)) {
      node.setAttribute('target', '_blank')
      node.setAttribute('rel', 'noopener noreferrer')
    }
  }
})

export function sanitizeHtml(html) {
  if (!html) return ''
  // 非浏览器环境（构建/测试）退化为简单剥离，避免 DOMPurify 在无 document 时报错
  if (typeof window === 'undefined') {
    return String(html)
      .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
      .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, '')
      .replace(/\son\w+\s*=\s*("[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .replace(/javascript:/gi, '')
  }
  return DOMPurify.sanitize(html, {
    ALLOWED_TAGS: Array.from(SAFE_TAGS),
    ALLOWED_ATTR: SAFE_ATTRS,
    // 移除 style 属性，避免 CSS 注入（position:fixed 覆盖层、url() 外联资源等）
    FORBID_ATTR: ['style'],
    // 禁止 data-* 属性（防止基于 data 属性的注入）
    ALLOW_DATA_ATTR: false,
    // URI 白名单：http/https、mailto、tel、锚点、站点相对路径，以及受限的栅格类型 data URI；
    // 明确禁止 data:image/svg+xml（SVG 在特定渲染上下文可携带脚本）
    ALLOWED_URI_REGEXP: /^(?:(?:https?:|mailto:|tel:|#|\/)|data:image\/(?:png|jpe?g|gif|webp|bmp);)/i,
    ADD_ATTR: ['target', 'rel']
  })
}

export function truncate(str, n = 80) {
  if (!str) return ''
  const s = String(str).replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim()
  return s.length > n ? s.slice(0, n) + '…' : s
}

export function formatNumber(n) {
  if (n === null || n === undefined) return 0
  if (n >= 10000) return (n / 10000).toFixed(1) + 'w'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return n
}

// 取对象中的字段值
export function pick(obj, keys) {
  if (!obj) return {}
  const out = {}
  keys.forEach((k) => {
    out[k] = obj[k]
  })
  return out
}

/**
 * 将字符串(支持中文等非Latin1字符)编码为 base64
 * 用于内联 SVG / 数据 URI 场景
 */
export function utf8ToBase64(str) {
  return btoa(unescape(encodeURIComponent(str)))
}

/**
 * 密码复杂度校验
 * 规则：8-32位，至少包含3类字符（小写、大写、数字、特殊符号）
 * 特殊符号：!@#$%^&*()_+-=[]{}|;:,.?~
 * @param {string} password
 * @returns {object} { valid: boolean, message: string }
 */
export function validatePassword(password) {
  if (!password || typeof password !== 'string') {
    return { valid: false, message: '请输入密码' }
  }

  const len = password.length
  if (len < 8) {
    return { valid: false, message: '密码长度至少8位' }
  }
  if (len > 32) {
    return { valid: false, message: '密码长度不能超过32位' }
  }

  // 统计字符类别数量
  const hasLower = /[a-z]/.test(password)
  const hasUpper = /[A-Z]/.test(password)
  const hasDigit = /[0-9]/.test(password)
  const hasSpecial = /[!@#$%^&*()_+\-=\[\]{}|;:,.?~]/.test(password)

  const categoryCount = [hasLower, hasUpper, hasDigit, hasSpecial].filter(Boolean).length

  if (categoryCount < 3) {
    return {
      valid: false,
      message: '密码需包含至少3类字符：小写字母、大写字母、数字、特殊符号'
    }
  }

  return { valid: true, message: '' }
}
