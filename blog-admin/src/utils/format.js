import dayjs from 'dayjs'

/**
 * 格式化日期时间
 */
export function formatDate(value, pattern = 'YYYY-MM-DD HH:mm:ss') {
  if (!value) return '-'
  return dayjs(value).format(pattern)
}

/**
 * 格式化日期
 */
export function formatDay(value, pattern = 'YYYY-MM-DD') {
  if (!value) return '-'
  return dayjs(value).format(pattern)
}

/**
 * 文章状态
 */
export function articleStatusText(status) {
  const map = {
    0: { text: '草稿', type: 'info' },
    1: { text: '已发布', type: 'success' },
    2: { text: '已下架', type: 'warning' },
    3: { text: '待审核', type: 'danger' }
  }
  return map[status] || { text: '未知', type: 'info' }
}

/**
 * 用户角色
 */
export function roleText(role) {
  const r = String(role).toUpperCase()
  if (r === 'ADMIN' || r === '1') return { text: '管理员', type: 'danger' }
  return { text: '普通用户', type: 'info' }
}

/**
 * 用户状态
 */
export function userStatusText(status) {
  return status === 1 || status === true
    ? { text: '启用', type: 'success' }
    : { text: '禁用', type: 'info' }
}

/**
 * 评论状态
 */
export function commentStatusText(status) {
  const map = {
    0: { text: '待审核', type: 'warning' },
    1: { text: '已通过', type: 'success' },
    2: { text: '已拒绝', type: 'info' }
  }
  return map[status] || { text: '未知', type: 'info' }
}

/**
 * 截断文本
 */
export function truncate(text, max = 80) {
  if (!text) return ''
  if (text.length <= max) return text
  return text.slice(0, max) + '...'
}
