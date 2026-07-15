package com.blog.modules.agent.service.impl;

import com.blog.modules.agent.service.AgentStatsService;
import com.blog.modules.agent.vo.AgentStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI 调用统计实现：Redis 计数（固定窗口累计 + 每日分桶）。
 *
 * <p>不引入新表，纯 Redis INCR；统计读取失败也不影响主流程（写入走 try/catch 降级）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentStatsServiceImpl implements AgentStatsService {

    private final StringRedisTemplate redisTemplate;

    private static final String PREFIX = "blog:agent:stats:";
    private static final String K_TOTAL = PREFIX + "total";
    private static final String K_CAP = PREFIX + "cap:";
    private static final String K_MODE = PREFIX + "mode:";
    private static final String K_DAY = PREFIX + "day:";
    private static final Duration DAY_TTL = Duration.ofDays(120);
    private static final Duration COUNTER_TTL = Duration.ofDays(365);

    /** 受统计的能力集合（用于聚合时稳定遍历）。 */
    private static final Set<String> CAPABILITIES = Set.of("summary", "tags", "polish", "translate", "chat");

    @Override
    public void record(String capability, boolean mock) {
        try {
            redisTemplate.opsForValue().increment(K_TOTAL);
            redisTemplate.opsForValue().increment(K_CAP + capability);
            redisTemplate.opsForValue().increment(K_MODE + (mock ? "mock" : "real"));

            String day = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            String dayKey = K_DAY + day;
            redisTemplate.opsForValue().increment(dayKey);
            redisTemplate.expire(dayKey, DAY_TTL);

            // 累计类 key 给一个较长 TTL，避免无限驻留
            redisTemplate.expire(K_TOTAL, COUNTER_TTL);
        } catch (Exception e) {
            log.warn("AI 调用统计写入失败(已忽略): {}", e.getMessage());
        }
    }

    @Override
    public AgentStatsVO getStats() {
        AgentStatsVO vo = new AgentStatsVO();
        vo.setTotal(toLong(redisTemplate.opsForValue().get(K_TOTAL)));
        vo.setMockCount(toLong(redisTemplate.opsForValue().get(K_MODE + "mock")));
        vo.setRealCount(toLong(redisTemplate.opsForValue().get(K_MODE + "real")));

        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        vo.setToday(toLong(redisTemplate.opsForValue().get(K_DAY + today)));

        Map<String, Long> byCap = new LinkedHashMap<>();
        for (String cap : CAPABILITIES) {
            Long v = toLong(redisTemplate.opsForValue().get(K_CAP + cap));
            if (v != null && v > 0) {
                byCap.put(cap, v);
            }
        }
        vo.setByCapability(byCap);

        List<AgentStatsVO.DayCount> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String d = LocalDate.now().minusDays(i).format(DateTimeFormatter.ISO_LOCAL_DATE);
            AgentStatsVO.DayCount dc = new AgentStatsVO.DayCount();
            dc.setDate(d);
            dc.setCount(toLong(redisTemplate.opsForValue().get(K_DAY + d)));
            trend.add(dc);
        }
        vo.setTrend(trend);
        return vo;
    }

    private long toLong(String s) {
        if (s == null || s.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
