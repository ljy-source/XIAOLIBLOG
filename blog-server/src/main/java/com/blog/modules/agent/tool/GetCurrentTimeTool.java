package com.blog.modules.agent.tool;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 示例工具：返回当前日期、时间与星期几（无需任何外部依赖）。
 *
 * <p>它演示了「更多工具」如何被轻松接入——只要实现 {@link AgentTool} 并加
 * {@code @Component}，就会自动注册进 {@link AgentToolRegistry}，真实模型下可由
 * Agent 自主调用。天气 / 网页搜索等外部工具同理（需配 key，建议做 config-gated 注册）。</p>
 */
@Component
public class GetCurrentTimeTool implements AgentTool {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String name() {
        return "get_current_time";
    }

    @Override
    public String description() {
        return "获取当前日期、时间与星期几。当用户询问“今天几号”“现在几点”“星期几”等与时间相关问题时调用。";
    }

    @Override
    public Map<String, Object> parameters() {
        // 该工具无需入参
        return Map.of();
    }

    @Override
    public String execute(Map<String, Object> args) {
        LocalDateTime now = LocalDateTime.now();
        return String.format("当前时间：%s（%s，%s）",
                now.format(FMT),
                weekdayCn(now.getDayOfWeek()),
                now.format(DateTimeFormatter.ofPattern("yyyy年M月d日")));
    }

    private String weekdayCn(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> "星期一";
            case TUESDAY -> "星期二";
            case WEDNESDAY -> "星期三";
            case THURSDAY -> "星期四";
            case FRIDAY -> "星期五";
            case SATURDAY -> "星期六";
            case SUNDAY -> "星期日";
        };
    }
}
