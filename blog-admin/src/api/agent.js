import request from '@/utils/request'

/** 管理端：获取 AI 调用统计（总量 / 今日 / mock vs 真实 / 各能力 / 近 7 天趋势） */
export function getAgentStats() {
  return request.get('/v1/admin/agent/stats')
}
