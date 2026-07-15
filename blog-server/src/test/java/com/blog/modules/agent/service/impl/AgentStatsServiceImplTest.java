package com.blog.modules.agent.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AgentStatsServiceImpl 单元测试：覆盖 record 计数写入、getStats 聚合读取。
 * Redis 用 Mockito 隔离，不依赖真实 Redis。
 */
@ExtendWith(MockitoExtension.class)
class AgentStatsServiceImplTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;

    private AgentStatsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AgentStatsServiceImpl(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    @Test
    void record_incrementsAllCounters() {
        service.record("chat", true);

        verify(valueOps).increment("blog:agent:stats:total");
        verify(valueOps).increment("blog:agent:stats:cap:chat");
        verify(valueOps).increment("blog:agent:stats:mode:mock");
        verify(valueOps).increment(startsWith("blog:agent:stats:day:"));
    }

    @Test
    void getStats_aggregatesFromRedis() {
        when(valueOps.get(anyString())).thenAnswer(inv -> {
            String k = inv.getArgument(0);
            if ("blog:agent:stats:total".equals(k)) return "42";
            if ("blog:agent:stats:mode:mock".equals(k)) return "10";
            if ("blog:agent:stats:mode:real".equals(k)) return "5";
            if ("blog:agent:stats:cap:summary".equals(k)) return "7";
            if ("blog:agent:stats:cap:tags".equals(k)) return "2";
            if (k.startsWith("blog:agent:stats:day:")) return "1";
            return null;
        });

        var vo = service.getStats();
        assertEquals(42, vo.getTotal());
        assertEquals(10, vo.getMockCount());
        assertEquals(5, vo.getRealCount());
        assertEquals(1, vo.getToday());
        assertEquals(7, vo.getByCapability().get("summary"));
        assertEquals(2, vo.getByCapability().get("tags"));
        // 仅 summary / tags 有计数，其余能力不出现
        assertEquals(2, vo.getByCapability().size());
        // 近 7 天趋势
        assertEquals(7, vo.getTrend().size());
        assertTrue(vo.getTrend().stream().allMatch(d -> d.getCount() == 1));
    }
}
