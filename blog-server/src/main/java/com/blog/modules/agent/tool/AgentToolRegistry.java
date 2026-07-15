package com.blog.modules.agent.tool;

import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 工具注册表：收集所有 {@link AgentTool} Bean，并提供「构建 OpenAI 工具定义」与「执行」能力。
 *
 * <p>新增工具只需将其声明为 Spring Bean（实现 {@link AgentTool}）即可自动接入，无需改动编排器。</p>
 */
@Slf4j
@Component
public class AgentToolRegistry {

    private final Map<String, AgentTool> index = new ConcurrentHashMap<>();

    public AgentToolRegistry(List<AgentTool> tools) {
        if (tools != null) {
            for (AgentTool t : tools) {
                index.put(t.name(), t);
            }
        }
    }

    /** 按名称取工具。 */
    public AgentTool get(String name) {
        return index.get(name);
    }

    /** 当前已注册工具数。 */
    public int size() {
        return index.size();
    }

    /** 构建 OpenAI 兼容的工具定义列表，用于请求体 tools 字段。 */
    public List<JSONObject> buildToolDefs() {
        List<JSONObject> defs = new ArrayList<>();
        for (AgentTool t : index.values()) {
            JSONObject fn = new JSONObject();
            fn.put("name", t.name());
            fn.put("description", t.description());
            fn.put("parameters", new JSONObject(t.parameters()));
            JSONObject def = new JSONObject();
            def.put("type", "function");
            def.put("function", fn);
            defs.add(def);
        }
        return defs;
    }

    /** 执行指定工具，异常被吞掉并转为错误观察文本，避免中断 ReAct 循环。 */
    public String execute(String name, Map<String, Object> args) {
        AgentTool tool = index.get(name);
        if (tool == null) {
            return "未知工具: " + name;
        }
        try {
            return tool.execute(args == null ? Map.of() : args);
        } catch (Exception e) {
            log.warn("工具 {} 执行失败: {}", name, e.getMessage());
            return "工具执行出错: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }
}
