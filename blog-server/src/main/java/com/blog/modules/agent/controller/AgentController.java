package com.blog.modules.agent.controller;

import com.blog.common.ratelimit.RateLimit;
import com.blog.common.result.Result;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.dto.AiAssistDTO;
import com.blog.modules.agent.service.ArticleAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 写作助手（编辑场景，需登录）。
 *
 * <p>路径挂在 {@code /api/v1/user/agent}，天然落入 SecurityConfig 的
 * {@code /api/v1/user/**} 鉴权规则，无需额外配置。</p>
 */
@Tag(name = "AI 写作助手")
@RestController
@RequestMapping("/api/v1/user/agent")
@RequiredArgsConstructor
public class AgentController {

    private final ArticleAssistantService assistant;
    private final AgentProperties props;

    @Operation(summary = "AI 能力状态（前端据此显隐入口）")
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        Map<String, Object> data = new HashMap<>();
        data.put("enabled", props.isEnabled());
        data.put("mock", props.isMockMode());
        data.put("model", props.isMockMode() ? "mock" : props.resolveModel());
        return Result.success(data);
    }

    @Operation(summary = "生成文章摘要")
    @RateLimit(name = "agent-assist", by = "user", limit = 30, window = 60)
    @PostMapping("/summary")
    public Result<Map<String, Object>> summary(@Valid @RequestBody AiAssistDTO dto) {
        String summary = assistant.summary(dto.getTitle(), dto.getContent());
        Map<String, Object> data = new HashMap<>();
        data.put("summary", summary);
        return Result.success(data);
    }

    @Operation(summary = "建议标签")
    @RateLimit(name = "agent-assist", by = "user", limit = 30, window = 60)
    @PostMapping("/tags")
    public Result<Map<String, Object>> tags(@Valid @RequestBody AiAssistDTO dto) {
        int topN = dto.getTopN() == null ? 5 : dto.getTopN();
        List<String> tags = assistant.tags(dto.getTitle(), dto.getContent(), topN);
        Map<String, Object> data = new HashMap<>();
        data.put("tags", tags);
        return Result.success(data);
    }

    @Operation(summary = "全文润色")
    @RateLimit(name = "agent-assist", by = "user", limit = 30, window = 60)
    @PostMapping("/polish")
    public Result<Map<String, Object>> polish(@Valid @RequestBody AiAssistDTO dto) {
        String content = assistant.polish(dto.getTitle(), dto.getContent());
        Map<String, Object> data = new HashMap<>();
        data.put("content", content);
        return Result.success(data);
    }

    @Operation(summary = "翻译正文")
    @RateLimit(name = "agent-assist", by = "user", limit = 30, window = 60)
    @PostMapping("/translate")
    public Result<Map<String, Object>> translate(@Valid @RequestBody AiAssistDTO dto) {
        String content = assistant.translate(dto.getContent(), dto.getTargetLang());
        Map<String, Object> data = new HashMap<>();
        data.put("content", content);
        return Result.success(data);
    }
}
