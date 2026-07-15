package com.blog.modules.agent.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * AI 调用统计视图对象，供管理端展示。
 */
@Data
public class AgentStatsVO {

    /** 累计调用总次数。 */
    private long total;

    /** 今日调用次数（按本地日期分桶）。 */
    private long today;

    /** 演示模式（mock）调用次数。 */
    private long mockCount;

    /** 真实模型调用次数。 */
    private long realCount;

    /** 各能力调用分布：summary / tags / polish / translate / chat。 */
    private Map<String, Long> byCapability;

    /** 近 7 天每日调用趋势。 */
    private List<DayCount> trend;

    @Data
    public static class DayCount {
        private String date;
        private long count;
    }
}
