package com.blog.modules.agent.controller;

import com.blog.common.result.Result;
import com.blog.modules.agent.service.AgentStatsService;
import com.blog.modules.agent.vo.AgentStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 AI 调用统计。路径 {@code /api/v1/admin/agent/**}，
 * 天然落入 SecurityConfig 的 {@code /api/v1/admin/**}（hasRole ADMIN）规则。
 */
@Tag(name = "AI 调用统计(管理端)")
@RestController
@RequestMapping("/api/v1/admin/agent")
@RequiredArgsConstructor
public class AgentAdminController {

    private final AgentStatsService statsService;

    @Operation(summary = "AI 调用统计（总量 / 今日 / mock vs 真实 / 各能力 / 近 7 天趋势）")
    @GetMapping("/stats")
    public Result<AgentStatsVO> stats() {
        return Result.success(statsService.getStats());
    }
}
