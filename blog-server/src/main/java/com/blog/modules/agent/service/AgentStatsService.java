package com.blog.modules.agent.service;

import com.blog.modules.agent.vo.AgentStatsVO;

/**
 * AI 调用统计：埋点计数 + 聚合查询。
 *
 * <p>计数写入 Redis（零额外表、低开销），key 集中在 {@code blog:agent:stats:} 下。
 * 管理端通过 {@code /api/v1/admin/agent/stats} 读取聚合结果。</p>
 */
public interface AgentStatsService {

    /**
     * 记录一次 AI 能力调用。
     *
     * @param capability 能力名：summary / tags / polish / translate / chat
     * @param mock       是否为演示（mock）模式
     */
    void record(String capability, boolean mock);

    /**
     * 读取聚合统计。
     */
    AgentStatsVO getStats();
}
