package com.blog.modules.stats.service;

import java.util.List;
import java.util.Map;

public interface DashboardService {
    /** 后台仪表盘核心数据 */
    Map<String, Object> dashboard();

    /** 最近 N 天每天文章/评论数 */
    List<Map<String, Object>> recentTrend(int days);
}
