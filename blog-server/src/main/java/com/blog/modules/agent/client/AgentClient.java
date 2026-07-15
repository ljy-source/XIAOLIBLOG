package com.blog.modules.agent.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.blog.common.exception.BizException;
import com.blog.modules.agent.config.AgentProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM 低层客户端：封装对 OpenAI 兼容 {@code /chat/completions} 接口的调用。
 *
 * <p>只依赖 Spring Boot 3.2 自带的 {@link RestClient} 与已引入的 fastjson2，
 * 不新增任何 Maven 依赖。可适配 OpenAI / DeepSeek / 通义千问 / Kimi / Ollama 等。</p>
 *
 * <p>base-url 与 model 通过 {@link AgentProperties#resolveBaseUrl()} / {@link AgentProperties#resolveModel()}
 * 解析：显式配置优先，未配置时按 {@code provider} 取默认值，因此"接真实大模型"通常只需配服务商 + Key。</p>
 *
 * <p>Ollama 等本地部署通常<b>无需 API Key</b>：此时 {@link AgentProperties#isRealReady()} 已放宽，
 * 且本客户端不会发送空的 {@code Authorization} 头，避免对本地服务造成干扰。</p>
 *
 * <p>提供两类能力：
 * <ul>
 *   <li>{@link #chat(List)}：一次性对话（写作辅助等，无需工具）；</li>
 *   <li>{@link #complete(List, List)}：携带工具定义的补全，支撑 ReAct 循环。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentClient {

    private final AgentProperties props;

    private volatile RestClient restClient;

    /** 懒加载构建 RestClient，带连接/读取超时。 */
    private RestClient client() {
        if (restClient == null) {
            synchronized (this) {
                if (restClient == null) {
                    int timeoutMs = (int) (props.getTimeoutSeconds() * 1000L);
                    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
                    factory.setConnectTimeout(timeoutMs);
                    factory.setReadTimeout(timeoutMs);
                    restClient = RestClient.builder()
                            .baseUrl(props.resolveBaseUrl())
                            .requestFactory(factory)
                            .build();
                }
            }
        }
        return restClient;
    }

    /**
     * POST 到 {@code /chat/completions}。
     * 仅当配置了 API Key 时才携带 {@code Authorization} 头；本地 Ollama 免 key 时不发送，避免误带空的 Bearer。
     */
    private String postJson(JSONObject body) {
        var spec = client().post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body.toJSONString());
        if (props.hasApiKey()) {
            spec = spec.header("Authorization", "Bearer " + props.getApiKey());
        }
        return spec.retrieve().body(String.class);
    }

    /**
     * 发起一次对话补全（无工具），返回模型的文本回复。
     */
    public String chat(List<ChatMessage> messages) {
        if (!props.isRealReady()) {
            throw new BizException(500, "AI 服务未正确配置（缺少 API Key 或未启用）");
        }
        JSONObject body = new JSONObject();
        body.put("model", props.resolveModel());
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        // 本地 Ollama（qwen3 等推理模型）关闭思考，避免思考链耗尽 token 预算导致 content 为空。
        // 旧版 Ollama 可能忽略该参数，故同时依赖上调的 max_tokens 兜底。
        if (props.isLocalProvider()) {
            body.put("think", false);
        }
        body.put("messages", toJsonMessages(messages));

        try {
            String resp = postJson(body);
            return parseContent(resp);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用 LLM 失败: {}", e.getMessage());
            throw new BizException(500, "AI 服务调用失败，请稍后重试");
        }
    }

    /**
     * 发起携带工具定义的补全，支撑 ReAct 循环。
     *
     * @param messages 对话消息（含系统/用户/助手/工具多角色）
     * @param tools    工具定义（OpenAI 兼容的 function 列表），可空
     * @return 补全结果（可能含工具调用）
     */
    public ChatCompletionResult complete(List<ChatMessage> messages, List<JSONObject> tools) {
        if (!props.isRealReady()) {
            throw new BizException(500, "AI 服务未正确配置（缺少 API Key 或未启用）");
        }
        JSONObject body = new JSONObject();
        body.put("model", props.resolveModel());
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        if (props.isLocalProvider()) {
            body.put("think", false);
        }
        body.put("messages", toJsonMessages(messages));
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }

        try {
            String resp = postJson(body);
            return parseCompletion(resp);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用 LLM 失败: {}", e.getMessage());
            throw new BizException(500, "AI 服务调用失败，请稍后重试");
        }
    }

    /** 解析 OpenAI 协议返回体，取第一条 choice 的 message.content。 */
    private String parseContent(String resp) {
        if (resp == null || resp.isBlank()) {
            throw new BizException(500, "AI 服务返回为空");
        }
        JSONObject json = JSON.parseObject(resp);
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new BizException(500, "AI 服务返回格式异常");
        }
        String content = choices.getJSONObject(0)
                .getJSONObject("message")
                .getString("content");
        return content == null ? "" : content.trim();
    }

    /** 解析完整补全结果（含工具调用）。 */
    private ChatCompletionResult parseCompletion(String resp) {
        if (resp == null || resp.isBlank()) {
            throw new BizException(500, "AI 服务返回为空");
        }
        JSONObject json = JSON.parseObject(resp);
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new BizException(500, "AI 服务返回格式异常");
        }
        JSONObject choice = choices.getJSONObject(0);
        JSONObject message = choice.getJSONObject("message");
        String content = message.getString("content");
        String finishReason = choice.getString("finish_reason");

        List<ToolCall> calls = new ArrayList<>();
        JSONArray tcs = message.getJSONArray("tool_calls");
        if (tcs != null) {
            for (int i = 0; i < tcs.size(); i++) {
                JSONObject tc = tcs.getJSONObject(i);
                String id = tc.getString("id");
                JSONObject fn = tc.getJSONObject("function");
                String name = fn == null ? null : fn.getString("name");
                String args = fn == null ? "{}" : fn.getString("arguments");
                calls.add(new ToolCall(id, name, args));
            }
        }
        return new ChatCompletionResult(content, calls, finishReason);
    }

    /** 将消息列表序列化为 OpenAI 协议请求体（含工具调用结构）。 */
    private JSONArray toJsonMessages(List<ChatMessage> messages) {
        JSONArray arr = new JSONArray();
        for (ChatMessage m : messages) {
            JSONObject o = new JSONObject();
            o.put("role", m.getRole());
            if (m.getContent() != null) {
                o.put("content", m.getContent());
            }
            if (m.getName() != null) {
                o.put("name", m.getName());
            }
            if (m.getToolCallId() != null) {
                o.put("tool_call_id", m.getToolCallId());
            }
            if (m.getToolCalls() != null && !m.getToolCalls().isEmpty()) {
                JSONArray tcs = new JSONArray();
                for (ToolCall tc : m.getToolCalls()) {
                    JSONObject t = new JSONObject();
                    t.put("id", tc.id());
                    t.put("type", "function");
                    JSONObject fn = new JSONObject();
                    fn.put("name", tc.name());
                    fn.put("arguments", tc.arguments() == null ? "{}" : tc.arguments());
                    t.put("function", fn);
                    tcs.add(t);
                }
                o.put("tool_calls", tcs);
            }
            arr.add(o);
        }
        return arr;
    }
}
