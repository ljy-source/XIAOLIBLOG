package com.blog.modules.agent.tool;

import java.util.Map;

/**
 * Agent 工具抽象——这是"真·Agent"的灵魂。
 *
 * <p>每个工具向 LLM 声明自己的能力（名称 + 描述 + 入参 JSON Schema），
 * 并在本地执行、返回观察结果文本。新增一个站点能力，只需写一个实现类并注册为 Spring Bean。</p>
 */
public interface AgentTool {

    /** 工具名称，模型据此调用，需全局唯一（如 search_articles）。 */
    String name();

    /** 给 LLM 看的能力说明，直接影响模型是否会正确使用本工具。 */
    String description();

    /**
     * 入参的 JSON Schema 描述，形如：
     * <pre>{ "type":"object", "properties":{ "keyword":{ "type":"string" } }, "required":["keyword"] }</pre>
     */
    Map<String, Object> parameters();

    /**
     * 执行工具，返回给 LLM 的观察结果文本（请保持简洁，避免 token 浪费）。
     *
     * @param args 模型传入的入参（已解析为 Map）
     * @return 观察结果文本
     */
    String execute(Map<String, Object> args);
}
