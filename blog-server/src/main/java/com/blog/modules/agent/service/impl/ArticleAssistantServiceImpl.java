package com.blog.modules.agent.service.impl;

import com.blog.common.exception.BizException;
import com.blog.modules.agent.client.AgentClient;
import com.blog.modules.agent.client.ChatMessage;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.service.AgentStatsService;
import com.blog.modules.agent.service.ArticleAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 写作辅助实现：根据配置在「真实 LLM」与「本地演示 mock」之间切换。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleAssistantServiceImpl implements ArticleAssistantService {

    private final AgentProperties props;
    private final AgentClient agentClient;
    private final AgentStatsService agentStats;

    /** 常见技术词典，用于 mock 模式的标签抽取。 */
    private static final String[] TECH_DICT = {
            "Spring Boot", "Spring Security", "Spring", "Redis", "MySQL", "Vue", "Vite",
            "JWT", "MyBatis", "Docker", "Kubernetes", "Nginx", "Java", "JavaScript",
            "TypeScript", "Python", "Go", "Rust", "Linux", "Git", "Maven", "Gradle",
            "Kafka", "RabbitMQ", "Elasticsearch", "MongoDB", "GraphQL", "REST", "gRPC",
            "微服务", "分布式", "高并发", "缓存", "限流", "安全", "算法", "数据库",
            "前端", "后端", "架构", "性能优化", "单元测试", "设计模式"
    };

    private static final Set<String> STOPWORDS = Set.of(
            "the", "and", "for", "with", "this", "that", "you", "your", "are", "was",
            "http", "https", "com", "www", "html", "code", "use", "using", "can", "will"
    );

    @Override
    public String summary(String title, String content) {
        ensureEnabled();
        String result;
        if (props.isMockMode()) {
            result = mockSummary(content);
        } else {
            List<ChatMessage> messages = List.of(
                    ChatMessage.system("你是专业的中文技术博客编辑。请为用户的文章生成一段 80-120 字的摘要，"
                            + "语言凝练、突出重点，直接输出摘要文本，不要任何前缀、解释或引号。"),
                    ChatMessage.user(buildTitleContent(title, content))
            );
            result = agentClient.chat(messages);
        }
        agentStats.record("summary", props.isMockMode());
        return result;
    }

    @Override
    public List<String> tags(String title, String content, int topN) {
        ensureEnabled();
        int n = topN <= 0 ? 5 : Math.min(topN, 10);
        List<String> result;
        if (props.isMockMode()) {
            result = mockTags(title, content, n);
        } else {
            List<ChatMessage> messages = List.of(
                    ChatMessage.system("你是技术博客的标签助手。请根据文章内容提炼最多 " + n
                            + " 个精准的技术标签，用中文或通用技术名词，"
                            + "只输出标签本身，用英文逗号分隔，不要编号、不要解释。"),
                    ChatMessage.user(buildTitleContent(title, content))
            );
            result = parseTags(agentClient.chat(messages), n);
        }
        agentStats.record("tags", props.isMockMode());
        return result;
    }

    @Override
    public String polish(String title, String content) {
        ensureEnabled();
        String result;
        if (props.isMockMode()) {
            result = "> [本地演示模式] 未接入真实模型，以下为原文，仅做占位。\n\n" + content;
        } else {
            List<ChatMessage> messages = List.of(
                    ChatMessage.system("你是资深中文技术编辑。请润色用户提供的 Markdown 文章，"
                            + "使表达更流畅专业，但严格保持原意与 Markdown 结构（标题、代码块、列表等），"
                            + "只输出润色后的 Markdown 正文，不要任何额外说明。"),
                    ChatMessage.user(buildTitleContent(title, content))
            );
            result = agentClient.chat(messages);
        }
        agentStats.record("polish", props.isMockMode());
        return result;
    }

    @Override
    public String translate(String content, String targetLang) {
        ensureEnabled();
        String lang = (targetLang == null || targetLang.isBlank()) ? "en" : targetLang.trim();
        String result;
        if (props.isMockMode()) {
            result = "> [本地演示模式] 目标语言 " + lang + "，未接入真实模型，以下为原文占位。\n\n" + content;
        } else {
            List<ChatMessage> messages = List.of(
                    ChatMessage.system("你是专业翻译。请把用户的 Markdown 文章翻译成目标语言【" + lang + "】，"
                            + "保留所有 Markdown 结构与代码块内容不译，只输出译文，不要解释。"),
                    ChatMessage.user(content)
            );
            result = agentClient.chat(messages);
        }
        agentStats.record("translate", props.isMockMode());
        return result;
    }

    // ---------------- 内部方法 ----------------

    private void ensureEnabled() {
        if (!props.isEnabled()) {
            throw new BizException(503, "AI 助手当前未启用");
        }
        // 真实模式（非 mock）下，用 isRealReady() 判断是否就绪：
        // 云端厂商需 API Key，本地 Ollama 免 Key（isLocalProvider=true 即视为就绪）。
        // 注意：不能用 "!hasApiKey()" 直接判断，否则会错误拦截本地 Ollama。
        if (!props.isMockMode() && !props.isRealReady()) {
            throw new BizException(503, "AI 助手未就绪：请配置 API Key 或确认本地模型(Ollama)已启动");
        }
    }

    private String buildTitleContent(String title, String content) {
        StringBuilder sb = new StringBuilder();
        if (title != null && !title.isBlank()) {
            sb.append("标题：").append(title).append("\n\n");
        }
        sb.append("正文：\n").append(content);
        return sb.toString();
    }

    private List<String> parseTags(String raw, int n) {
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        String[] parts = raw.split("[,，、\\n]+");
        List<String> tags = new ArrayList<>();
        for (String p : parts) {
            String t = p.replaceAll("^[\\s\\d.、\\-*#]+", "").trim();
            if (!t.isEmpty() && !tags.contains(t)) {
                tags.add(t);
            }
            if (tags.size() >= n) {
                break;
            }
        }
        return tags;
    }

    // ---------------- mock 规则实现 ----------------

    /** 取正文纯文本首段前 ~100 字作为摘要。 */
    private String mockSummary(String content) {
        String plain = stripMarkdown(content);
        if (plain.isEmpty()) {
            return "（暂无可用于生成摘要的正文内容）";
        }
        // 取第一句或前 100 字
        int end = Math.min(plain.length(), 100);
        String s = plain.substring(0, end);
        int period = indexOfAny(s, '。', '！', '？', '.', '!', '?');
        if (period > 20) {
            s = s.substring(0, period + 1);
        } else if (plain.length() > 100) {
            s = s + "…";
        }
        return s.trim();
    }

    /** 基于技术词典命中 + 英文高频词，抽取 mock 标签。 */
    private List<String> mockTags(String title, String content, int n) {
        String text = (title == null ? "" : title) + "\n" + (content == null ? "" : content);
        String lower = text.toLowerCase();
        Map<String, Integer> scored = new LinkedHashMap<>();

        // 1) 技术词典命中（按出现次数计分，词典优先）
        for (String term : TECH_DICT) {
            int idx = 0, cnt = 0;
            String tl = term.toLowerCase();
            while ((idx = lower.indexOf(tl, idx)) >= 0) {
                cnt++;
                idx += tl.length();
            }
            if (cnt > 0) {
                scored.put(term, 1000 + cnt); // 词典命中给高基础分
            }
        }

        // 2) 英文单词高频兜底
        Matcher m = Pattern.compile("[A-Za-z][A-Za-z0-9+#.\\-]{2,}").matcher(text);
        Map<String, Integer> wordFreq = new LinkedHashMap<>();
        while (m.find()) {
            String w = m.group();
            String wl = w.toLowerCase();
            if (STOPWORDS.contains(wl) || wl.length() < 3) {
                continue;
            }
            wordFreq.merge(w, 1, Integer::sum);
        }
        wordFreq.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .forEach(e -> scored.putIfAbsent(e.getKey(), e.getValue()));

        return scored.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .map(Map.Entry::getKey)
                .distinct()
                .limit(n)
                .toList();
    }

    /** 去除常见 Markdown 标记，得到近似纯文本。 */
    private String stripMarkdown(String md) {
        if (md == null) {
            return "";
        }
        String s = md;
        s = s.replaceAll("(?s)```.*?```", " ");      // 代码块
        s = s.replaceAll("`[^`]*`", " ");             // 行内代码
        s = s.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " "); // 图片
        s = s.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1"); // 链接保留文字
        s = s.replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", ""); // 标题符号
        s = s.replaceAll("[*_>#~\\-]+", " ");        // 其它标记
        s = s.replaceAll("\\s+", " ");
        return s.trim();
    }

    private int indexOfAny(String s, char... chars) {
        for (int i = 0; i < s.length(); i++) {
            for (char c : chars) {
                if (s.charAt(i) == c) {
                    return i;
                }
            }
        }
        return -1;
    }
}
