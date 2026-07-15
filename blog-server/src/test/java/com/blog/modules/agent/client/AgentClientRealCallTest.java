package com.blog.modules.agent.client;

import com.alibaba.fastjson2.JSONObject;
import com.blog.common.exception.BizException;
import com.blog.modules.agent.config.AgentProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AgentClient 真实调用验证：用 JDK 内置 {@link HttpServer} 在本地 stub 一个 OpenAI 兼容的
 * /v1/chat/completions 端点，证明 chat()/complete() 能正确解析真实协议返回体
 * （含 tool_calls 的 ReAct 结构）。这样"接真实大模型"的底层通路有端到端测试覆盖，
 * 而不是只能靠 mock。
 */
class AgentClientRealCallTest {

    private static HttpServer server;
    private static int port;
    private static final AtomicReference<String> lastBody = new AtomicReference<>("");
    private static final AtomicReference<Boolean> lastAuth = new AtomicReference<>(false);

    @BeforeAll
    static void startStub() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] req = exchange.getRequestBody().readAllBytes();
            lastBody.set(new String(req, StandardCharsets.UTF_8));
            lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization") != null);
            String resp;
            if (lastBody.get().contains("\"tools\"")) {
                // 带工具的请求：返回一次工具调用，验证 ReAct 解析
                resp = "{\"choices\":[{\"index\":0,\"finish_reason\":\"tool_calls\","
                        + "\"message\":{\"role\":\"assistant\",\"content\":null,"
                        + "\"tool_calls\":[{\"id\":\"call_1\",\"type\":\"function\","
                        + "\"function\":{\"name\":\"search_articles\","
                        + "\"arguments\":\"{\\\"keyword\\\":\\\"redis\\\"}\"}}]}}]}";
            } else {
                resp = "{\"choices\":[{\"index\":0,\"finish_reason\":\"stop\","
                        + "\"message\":{\"role\":\"assistant\",\"content\":\"你好，我是真实模型返回的回复。\"}}]}";
            }
            byte[] bytes = resp.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterAll
    static void stopStub() {
        if (server != null) {
            server.stop(0);
        }
    }

    private AgentProperties realProps() {
        AgentProperties p = new AgentProperties();
        p.setEnabled(true);
        p.setMock(false);
        p.setApiKey("test-key");
        p.setBaseUrl("http://127.0.0.1:" + port + "/v1");
        p.setModel("test-model");
        return p;
    }

    @Test
    void chat_parses_content_from_real_endpoint() {
        AgentClient client = new AgentClient(realProps());
        String text = client.chat(List.of(ChatMessage.user("你好")));
        assertEquals("你好，我是真实模型返回的回复。", text);
        assertFalse(lastBody.get().contains("\"tools\""), "无工具请求不应带 tools 字段");
    }

    @Test
    void complete_parses_tool_calls_from_real_endpoint() {
        AgentClient client = new AgentClient(realProps());
        List<JSONObject> tools = List.of(new JSONObject());
        ChatCompletionResult res = client.complete(List.of(ChatMessage.user("搜索 redis 文章")), tools);
        assertTrue(res.hasToolCalls());
        assertEquals(1, res.toolCalls().size());
        assertEquals("search_articles", res.toolCalls().get(0).name());
        assertTrue(lastBody.get().contains("\"tools\""), "带工具请求应带 tools 字段");
    }

    @Test
    void chat_throws_when_not_real_ready() {
        AgentProperties p = new AgentProperties();
        p.setEnabled(true);
        p.setMock(false);
        p.setApiKey(""); // 无 key（默认 openai 需要 key）
        AgentClient client = new AgentClient(p);
        assertThrows(BizException.class, () -> client.chat(List.of(ChatMessage.user("x"))));
    }

    @Test
    void ollama_real_ready_without_api_key() {
        // Ollama 本地部署通常无需 API Key：enabled + 非 mock 即视为就绪，且不应发送 Authorization 头
        AgentProperties p = new AgentProperties();
        p.setEnabled(true);
        p.setMock(false);
        p.setProvider("ollama");
        p.setApiKey(""); // 本地 Ollama 无需 key
        p.setBaseUrl("http://127.0.0.1:" + port + "/v1");
        p.setModel("qwen3:4b");
        AgentClient client = new AgentClient(p);
        String text = client.chat(List.of(ChatMessage.user("你好")));
        assertEquals("你好，我是真实模型返回的回复。", text);
        assertFalse(lastAuth.get(), "Ollama 免 key 时不应发送 Authorization 头");
    }
}
